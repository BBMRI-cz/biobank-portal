package eu.bbmri_eric.portal.collection;

import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import eu.bbmri_eric.portal.biobank.DirectoryClient;
import eu.bbmri_eric.portal.setting.SettingService;
import eu.bbmri_eric.portal.setting.Settings;
import java.net.URI;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClientException;
import tools.jackson.databind.JsonNode;

@Component
public class CollectionDirectory {

  private static final String COLLECTIONS_QUERY =
      """
      query Collections($id: String) {
        Collections(limit: 1000, filter: {biobank: {id: {equals: [$id]}}}) {
          id name acronym description url withdrawn
          biobank { id }
          parent_collection { id }
          country { name }
          contact { id first_name last_name email }
          type { name }
          data_categories { name }
          order_of_magnitude { name }
          size number_of_donors
          materials { name }
          storage_temperatures { name }
          sex { name }
          age_low age_high
          age_unit { name }
        }
      }
      """;

  private static final String CONTACTS_QUERY =
      """
      query Contacts($id: String) {
        byBiobank: Persons(limit: 1000, filter: {biobanks: {id: {equals: [$id]}}}) {
          id first_name last_name email
        }
        byCollection: Persons(limit: 1000, filter: {collections: {biobank: {id: {equals: [$id]}}}}) {
          id first_name last_name email
        }
      }
      """;

  private static final Map<String, String> ONTOLOGIES =
      Map.of(
          "countries", "Countries",
          "types", "CollectionTypes",
          "dataCategories", "DataCategories",
          "ordersOfMagnitude", "SampleSizes",
          "materials", "MaterialTypes",
          "storageTemperatures", "StorageTemperatureTypes",
          "sex", "SexTypes",
          "ageUnits", "AgeUnits");

  private static final String ONTOLOGIES_QUERY = ontologiesQuery();

  private final DirectoryClient client;
  private final SettingService settings;
  private final Cache<String, CodeLists> codeLists =
      Caffeine.newBuilder().expireAfterWrite(Duration.ofHours(1)).maximumSize(10).build();

  CollectionDirectory(DirectoryClient client, SettingService settings) {
    this.client = client;
    this.settings = settings;
  }

  public List<DirectoryCollection> collections() {
    Settings current = settings.get();
    String biobankId = current.biobankDirectoryId();
    JsonNode data =
        query(current, directoryUri(current), COLLECTIONS_QUERY, Map.of("id", biobankId));
    List<DirectoryCollection> collections = new ArrayList<>();
    for (JsonNode node : data.path("Collections")) {
      if (biobankId.equals(node.path("biobank").path("id").asString(null))) {
        collections.add(toCollection(node));
      }
    }
    return collections;
  }

  public CodeLists codeLists() {
    Settings current = settings.get();
    String key = current.directoryUrl() + "|" + current.biobankDirectoryId();
    return codeLists.get(key, ignored -> loadCodeLists(current));
  }

  void evictCodeLists() {
    codeLists.invalidateAll();
  }

  private CodeLists loadCodeLists(Settings current) {
    URI directory = directoryUri(current);
    JsonNode ontologies =
        query(current, DirectoryClient.ontologiesUri(directory), ONTOLOGIES_QUERY, Map.of());
    JsonNode people =
        query(current, directory, CONTACTS_QUERY, Map.of("id", current.biobankDirectoryId()));
    Map<String, Contact> contacts = new LinkedHashMap<>();
    for (String alias : List.of("byBiobank", "byCollection")) {
      for (JsonNode person : people.path(alias)) {
        Contact contact = toContact(person);
        contacts.putIfAbsent(contact.id(), contact);
      }
    }
    return new CodeLists(
        codes(ontologies, "countries", Comparator.comparing(Code::label)),
        codes(ontologies, "types", Comparator.comparing(Code::label)),
        codes(ontologies, "dataCategories", Comparator.comparing(Code::label)),
        codes(ontologies, "ordersOfMagnitude", Comparator.comparing(Code::name)),
        codes(ontologies, "materials", Comparator.comparing(Code::label)),
        codes(ontologies, "storageTemperatures", Comparator.comparing(Code::label)),
        codes(ontologies, "sex", Comparator.comparing(Code::label)),
        codes(ontologies, "ageUnits", Comparator.comparing(Code::label)),
        contacts.values().stream()
            .sorted(
                Comparator.comparing(Contact::lastName, Comparator.nullsLast(String::compareTo)))
            .toList());
  }

  private JsonNode query(Settings current, URI uri, String query, Map<String, ?> variables) {
    try {
      return client.query(uri, current.directoryTimeout(), query, variables);
    } catch (RestClientException e) {
      throw new DirectoryUnavailableException(
          "The Directory at " + uri + " could not be read: " + e.getMessage(), e);
    }
  }

  private static URI directoryUri(Settings current) {
    return current
        .directoryUri()
        .orElseThrow(
            () ->
                new DirectoryUnavailableException(
                    "The Directory URL " + current.directoryUrl() + " is not a valid http(s) URL",
                    null));
  }

  private static String ontologiesQuery() {
    StringBuilder query = new StringBuilder("{");
    ONTOLOGIES.forEach(
        (alias, table) ->
            query
                .append(' ')
                .append(alias)
                .append(": ")
                .append(table)
                .append("(limit: 1000) { name label }"));
    return query.append(" }").toString();
  }

  private static List<Code> codes(JsonNode data, String alias, Comparator<Code> order) {
    List<Code> codes = new ArrayList<>();
    for (JsonNode node : data.path(alias)) {
      String name = node.path("name").asString(null);
      if (name != null) {
        codes.add(new Code(name, node.path("label").asString(name)));
      }
    }
    codes.sort(order);
    return List.copyOf(codes);
  }

  private static DirectoryCollection toCollection(JsonNode node) {
    JsonNode contact = node.path("contact");
    CollectionData data =
        new CollectionData(
            text(node, "name"),
            text(node, "acronym"),
            text(node, "description"),
            text(node, "url"),
            node.path("country").path("name").asString(null),
            contact.isObject() ? toContact(contact) : null,
            names(node.path("type")),
            names(node.path("data_categories")),
            node.path("order_of_magnitude").path("name").asString(null),
            integer(node, "size"),
            integer(node, "number_of_donors"),
            names(node.path("materials")),
            names(node.path("storage_temperatures")),
            names(node.path("sex")),
            integer(node, "age_low"),
            integer(node, "age_high"),
            node.path("age_unit").path("name").asString(null));
    return new DirectoryCollection(
        node.path("id").asString(),
        node.path("biobank").path("id").asString(),
        node.path("parent_collection").path("id").asString(null),
        node.path("withdrawn").asBoolean(false),
        data);
  }

  private static Contact toContact(JsonNode node) {
    return new Contact(
        node.path("id").asString(),
        text(node, "first_name"),
        text(node, "last_name"),
        text(node, "email"));
  }

  private static String text(JsonNode node, String field) {
    JsonNode value = node.path(field);
    return value.isNull() || value.isMissingNode() ? null : value.asString();
  }

  private static Integer integer(JsonNode node, String field) {
    JsonNode value = node.path(field);
    return value.isNumber() ? value.asInt() : null;
  }

  private static List<String> names(JsonNode array) {
    List<String> names = new ArrayList<>();
    for (JsonNode item : array) {
      String name = item.path("name").asString(null);
      if (name != null) {
        names.add(name);
      }
    }
    return names;
  }
}
