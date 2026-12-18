package eu.bbmri_eric.portal.collection;

import java.util.List;

public record CollectionUpdate(
    Long version,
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
    String ageUnit) {}
