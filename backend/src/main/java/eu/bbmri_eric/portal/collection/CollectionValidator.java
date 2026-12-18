package eu.bbmri_eric.portal.collection;

import java.net.URI;
import java.net.URISyntaxException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

final class CollectionValidator {

  private static final String REQUIRED = "is required";
  private static final String UNKNOWN_CODE = "is not in the Directory code list";
  private static final Pattern ID_SUFFIX = Pattern.compile("[A-Za-z0-9][A-Za-z0-9._-]{0,63}");

  private CollectionValidator() {}

  static CollectionData validate(CollectionUpdate update, CodeLists codeLists) {
    return validate(update, codeLists, Map.of());
  }

  static CollectionData validate(
      CollectionUpdate update, CodeLists codeLists, Map<String, String> otherErrors) {
    Map<String, String> errors = new LinkedHashMap<>(otherErrors);
    String name = required(errors, "name", update.name());
    String description = required(errors, "description", update.description());
    String url = blankToNull(update.url());
    if (url != null && !isHttpUrl(url)) {
      errors.put("url", "must be an http(s) URL");
    }
    String country = code(errors, "country", update.country(), codeLists.countries(), true);
    Contact contact = null;
    String contactId = blankToNull(update.contactId());
    if (contactId == null) {
      errors.put("contactId", REQUIRED);
    } else {
      contact = codeLists.contactsById().get(contactId);
      if (contact == null) {
        errors.put("contactId", "is not a contact of this biobank in the Directory");
      }
    }
    List<String> types = codes(errors, "types", update.types(), codeLists.types(), true);
    List<String> dataCategories =
        codes(errors, "dataCategories", update.dataCategories(), codeLists.dataCategories(), true);
    String orderOfMagnitude =
        code(
            errors,
            "orderOfMagnitude",
            update.orderOfMagnitude(),
            codeLists.ordersOfMagnitude(),
            true);
    nonNegative(errors, "size", update.size());
    nonNegative(errors, "numberOfDonors", update.numberOfDonors());
    if (update.size() != null
        && update.size() >= 0
        && orderOfMagnitude != null
        && !errors.containsKey("orderOfMagnitude")
        && !matchesMagnitude(update.size(), orderOfMagnitude)) {
      errors.put("size", "does not match the order of magnitude");
    }
    List<String> materials =
        codes(errors, "materials", update.materials(), codeLists.materials(), false);
    List<String> storageTemperatures =
        codes(
            errors,
            "storageTemperatures",
            update.storageTemperatures(),
            codeLists.storageTemperatures(),
            false);
    List<String> sex = codes(errors, "sex", update.sex(), codeLists.sex(), false);
    String ageUnit = code(errors, "ageUnit", update.ageUnit(), codeLists.ageUnits(), false);
    if ((update.ageLow() != null || update.ageHigh() != null) && ageUnit == null) {
      errors.putIfAbsent("ageUnit", "is required when an age is given");
    }
    if (update.ageLow() != null && update.ageHigh() != null && update.ageLow() > update.ageHigh()) {
      errors.put("ageHigh", "must not be lower than the lowest age");
    }
    if (!errors.isEmpty()) {
      throw new InvalidCollectionException(errors);
    }
    return new CollectionData(
        name,
        blankToNull(update.acronym()),
        description,
        url,
        country,
        contact,
        types,
        dataCategories,
        orderOfMagnitude,
        update.size(),
        update.numberOfDonors(),
        materials,
        storageTemperatures,
        sex,
        update.ageLow(),
        update.ageHigh(),
        ageUnit);
  }

  static String idSuffixError(String idSuffix) {
    if (idSuffix == null || idSuffix.isBlank()) {
      return REQUIRED;
    }
    return ID_SUFFIX.matcher(idSuffix).matches()
        ? null
        : "may only contain letters, digits, '.', '_' and '-', up to 64 characters";
  }

  static boolean matchesMagnitude(int size, String orderOfMagnitude) {
    int magnitude;
    try {
      magnitude = Integer.parseInt(orderOfMagnitude);
    } catch (NumberFormatException e) {
      return true;
    }
    int digits = size == 0 ? 1 : String.valueOf(size).length();
    return Math.max(digits - 1, 0) == magnitude;
  }

  private static String required(Map<String, String> errors, String field, String value) {
    String trimmed = blankToNull(value);
    if (trimmed == null) {
      errors.put(field, REQUIRED);
    }
    return trimmed;
  }

  private static String code(
      Map<String, String> errors, String field, String value, List<Code> codes, boolean required) {
    String trimmed = blankToNull(value);
    if (trimmed == null) {
      if (required) {
        errors.put(field, REQUIRED);
      }
      return null;
    }
    if (!names(codes).contains(trimmed)) {
      errors.put(field, UNKNOWN_CODE);
    }
    return trimmed;
  }

  private static List<String> codes(
      Map<String, String> errors,
      String field,
      List<String> values,
      List<Code> codes,
      boolean required) {
    List<String> selected = values == null ? List.of() : values;
    if (required && selected.isEmpty()) {
      errors.put(field, "needs at least one value");
      return selected;
    }
    Set<String> known = names(codes);
    List<String> unknown = selected.stream().filter(value -> !known.contains(value)).toList();
    if (!unknown.isEmpty()) {
      errors.put(field, UNKNOWN_CODE + ": " + String.join(", ", unknown));
    }
    return selected;
  }

  private static void nonNegative(Map<String, String> errors, String field, Integer value) {
    if (value != null && value < 0) {
      errors.put(field, "must not be negative");
    }
  }

  private static Set<String> names(List<Code> codes) {
    return codes.stream().map(Code::name).collect(Collectors.toSet());
  }

  private static String blankToNull(String value) {
    return value == null || value.isBlank() ? null : value.trim();
  }

  private static boolean isHttpUrl(String value) {
    try {
      URI uri = new URI(value);
      String scheme = uri.getScheme();
      return ("http".equalsIgnoreCase(scheme) || "https".equalsIgnoreCase(scheme))
          && uri.getHost() != null;
    } catch (URISyntaxException e) {
      return false;
    }
  }
}
