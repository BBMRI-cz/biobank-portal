package eu.bbmri_eric.portal.collection;

import java.util.List;

public record CollectionCreate(
    String idSuffix,
    String name,
    String acronym,
    String description,
    String url,
    String country,
    String contactId,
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

  CollectionUpdate fields() {
    return new CollectionUpdate(
        null,
        name,
        acronym,
        description,
        url,
        country,
        contactId,
        types,
        dataCategories,
        orderOfMagnitude,
        size,
        numberOfDonors,
        materials,
        storageTemperatures,
        sex,
        ageLow,
        ageHigh,
        ageUnit);
  }
}
