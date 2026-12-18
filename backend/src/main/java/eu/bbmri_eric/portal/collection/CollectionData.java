package eu.bbmri_eric.portal.collection;

import java.util.List;
import java.util.Objects;

public record CollectionData(
    String name,
    String acronym,
    String description,
    String url,
    String country,
    Contact contact,
    List<String> types,
    List<String> dataCategories,
    String orderOfMagnitude,
    Integer size,
    Integer numberOfDonors,
    List<String> materials,
    List<String> storageTemperatures,
    List<String> sex,
    Integer ageLow,
    Integer ageHigh,
    String ageUnit) {

  public CollectionData {
    types = normalize(types);
    dataCategories = normalize(dataCategories);
    materials = normalize(materials);
    storageTemperatures = normalize(storageTemperatures);
    sex = normalize(sex);
  }

  private static List<String> normalize(List<String> codes) {
    return codes == null
        ? List.of()
        : codes.stream().filter(Objects::nonNull).distinct().sorted().toList();
  }
}
