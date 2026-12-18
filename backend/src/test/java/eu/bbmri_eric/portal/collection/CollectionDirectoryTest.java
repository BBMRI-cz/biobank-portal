package eu.bbmri_eric.portal.collection;

import static eu.bbmri_eric.portal.collection.CollectionFixtures.BIOBANK;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyMap;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import eu.bbmri_eric.portal.biobank.DirectoryClient;
import eu.bbmri_eric.portal.setting.SettingService;
import eu.bbmri_eric.portal.setting.Settings;
import java.net.URI;
import java.time.Duration;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.web.client.RestClientException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

class CollectionDirectoryTest {

  private static final URI DIRECTORY =
      URI.create("https://directory.example.org/ERIC/directory/graphql");
  private static final URI ONTOLOGIES =
      URI.create("https://directory.example.org/DirectoryOntologies/graphql");

  private final DirectoryClient client = mock(DirectoryClient.class);
  private final SettingService settings = mock(SettingService.class);
  private final JsonMapper mapper = new JsonMapper();
  private CollectionDirectory directory;

  @BeforeEach
  void setUp() {
    when(settings.get())
        .thenReturn(
            new Settings(
                "Test Biobank",
                BIOBANK,
                DIRECTORY.toString(),
                5,
                true,
                "https://login.example.org",
                "biobank-portal",
                "openid"));
    directory = new CollectionDirectory(client, settings);
  }

  private JsonNode json(String json) {
    return mapper.readTree(json);
  }

  @Test
  void readsTheCollectionsOfTheBiobank() {
    when(client.query(
            eq(DIRECTORY), eq(Duration.ofSeconds(5)), any(), eq(java.util.Map.of("id", BIOBANK))))
        .thenReturn(
            json(
                """
                {"Collections": [
                  {"id": "bbmri-eric:ID:CZ_TEST:collection:Serum", "name": "Serum", "acronym": null,
                   "description": "Serum samples", "withdrawn": false,
                   "biobank": {"id": "bbmri-eric:ID:CZ_TEST"},
                   "parent_collection": {"id": "bbmri-eric:ID:CZ_TEST:collection:Blood"},
                   "country": {"name": "CZ"},
                   "contact": {"id": "c1", "first_name": "Eva", "last_name": "Nová", "email": "eva@example.org"},
                   "type": [{"name": "SAMPLE"}, {"name": "HOSPITAL"}],
                   "data_categories": [{"name": "Biological samples"}],
                   "order_of_magnitude": {"name": "2"},
                   "size": 300, "number_of_donors": null,
                   "materials": [{"name": "SERUM"}],
                   "sex": [{"name": "MALE"}, {"name": "FEMALE"}],
                   "age_low": 18, "age_high": 90, "age_unit": {"name": "YEAR"}},
                  {"id": "bbmri-eric:ID:CZ_OTHER:collection:X", "name": "X",
                   "biobank": {"id": "bbmri-eric:ID:CZ_OTHER"}}
                ]}
                """));

    assertThat(directory.collections())
        .singleElement()
        .satisfies(
            collection -> {
              assertThat(collection.id()).isEqualTo("bbmri-eric:ID:CZ_TEST:collection:Serum");
              assertThat(collection.parentId()).isEqualTo("bbmri-eric:ID:CZ_TEST:collection:Blood");
              assertThat(collection.withdrawn()).isFalse();
              CollectionData data = collection.data();
              assertThat(data.name()).isEqualTo("Serum");
              assertThat(data.acronym()).isNull();
              assertThat(data.contact())
                  .isEqualTo(new Contact("c1", "Eva", "Nová", "eva@example.org"));
              assertThat(data.types()).containsExactly("HOSPITAL", "SAMPLE");
              assertThat(data.orderOfMagnitude()).isEqualTo("2");
              assertThat(data.size()).isEqualTo(300);
              assertThat(data.numberOfDonors()).isNull();
              assertThat(data.storageTemperatures()).isEmpty();
              assertThat(data.sex()).containsExactly("FEMALE", "MALE");
              assertThat(data.ageUnit()).isEqualTo("YEAR");
            });
  }

  @Test
  void treatsAMissingResultAsNoCollections() {
    when(client.query(eq(DIRECTORY), any(), any(), anyMap())).thenReturn(json("{}"));

    assertThat(directory.collections()).isEmpty();
  }

  @Test
  void loadsAndCachesCodeLists() {
    when(client.query(eq(ONTOLOGIES), any(), any(), anyMap()))
        .thenReturn(
            json(
                """
                {"countries": [{"name": "SK", "label": "Slovakia"}, {"name": "CZ", "label": "Czech Republic"}],
                 "ordersOfMagnitude": [{"name": "1", "label": "10 - 100"}, {"name": "0", "label": "<10"}],
                 "materials": [{"name": "SERUM", "label": "Serum"}]}
                """));
    when(client.query(eq(DIRECTORY), any(), argThat(query -> query.contains("Persons")), anyMap()))
        .thenReturn(
            json(
                """
                {"byBiobank": [{"id": "c2", "first_name": "Petr", "last_name": "Malý", "email": "p@example.org"}],
                 "byCollection": [
                   {"id": "c1", "first_name": "Eva", "last_name": "Adamová", "email": "e@example.org"},
                   {"id": "c2", "first_name": "Petr", "last_name": "Malý", "email": "p@example.org"}]}
                """));

    CodeLists codeLists = directory.codeLists();
    directory.codeLists();

    assertThat(codeLists.countries()).extracting(Code::name).containsExactly("CZ", "SK");
    assertThat(codeLists.ordersOfMagnitude()).extracting(Code::name).containsExactly("0", "1");
    assertThat(codeLists.types()).isEmpty();
    assertThat(codeLists.contacts()).extracting(Contact::id).containsExactly("c1", "c2");
    verify(client, times(1)).query(eq(ONTOLOGIES), any(), any(), anyMap());
  }

  @Test
  void reportsAnUnreachableDirectory() {
    when(client.query(any(), any(), any(), anyMap())).thenThrow(new RestClientException("timeout"));

    assertThatThrownBy(() -> directory.collections())
        .isInstanceOf(DirectoryUnavailableException.class);
    assertThatThrownBy(() -> directory.codeLists())
        .isInstanceOf(DirectoryUnavailableException.class);
  }
}
