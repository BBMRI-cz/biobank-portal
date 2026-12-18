package eu.bbmri_eric.portal.collection;

import java.util.List;

final class CollectionFixtures {

  static final String BIOBANK = "bbmri-eric:ID:CZ_TEST";
  static final String OTHER_BIOBANK = "bbmri-eric:ID:CZ_OTHER";
  static final String SERUM = BIOBANK + ":collection:Serum";
  static final String DNA = BIOBANK + ":collection:DNA";
  static final Contact EVA =
      new Contact("bbmri-eric:contactID:CZ_TEST", "Eva", "Nová", "eva@example.org");
  static final Contact PETR =
      new Contact("bbmri-eric:contactID:CZ_TEST_2", "Petr", "Malý", "petr@example.org");

  static final CodeLists CODE_LISTS =
      new CodeLists(
          List.of(new Code("CZ", "Czech Republic"), new Code("SK", "Slovakia")),
          List.of(
              new Code("SAMPLE", "Sample collection"),
              new Code("CASE_CONTROL", "Case-Control"),
              new Code("NON_HUMAN", "Non-human")),
          List.of(
              new Code("Biological samples", "Biological samples"),
              new Code("Clinical dataset", "Clinical dataset")),
          List.of(new Code("0", "<10"), new Code("1", "10 - 100"), new Code("2", "100 - 1000")),
          List.of(
              new Code("SERUM", "Serum"), new Code("DNA", "DNA"), new Code("NAV", "Not available")),
          List.of(new Code("temperatureLN", "Liquid Nitrogen")),
          List.of(new Code("MALE", "Male"), new Code("FEMALE", "Female")),
          List.of(new Code("YEAR", "Year")),
          List.of(EVA, PETR));

  private CollectionFixtures() {}

  static CollectionData data(String name) {
    return new CollectionData(
        name,
        null,
        "Samples of " + name,
        null,
        "CZ",
        EVA,
        List.of("SAMPLE"),
        List.of("Biological samples"),
        "2",
        null,
        null,
        List.of("SERUM"),
        List.of(),
        List.of(),
        null,
        null,
        null);
  }

  static DirectoryCollection directory(String id, CollectionData data) {
    return new DirectoryCollection(id, BIOBANK, null, false, data);
  }

  static CollectionUpdate update(long version, CollectionData data) {
    return new CollectionUpdate(
        version,
        data.name(),
        data.acronym(),
        data.description(),
        data.url(),
        data.country(),
        data.contact() == null ? null : data.contact().id(),
        data.types(),
        data.dataCategories(),
        data.orderOfMagnitude(),
        data.size(),
        data.numberOfDonors(),
        data.materials(),
        data.storageTemperatures(),
        data.sex(),
        data.ageLow(),
        data.ageHigh(),
        data.ageUnit());
  }

  static CollectionData renamed(CollectionData data, String name) {
    return new CollectionData(
        name,
        data.acronym(),
        data.description(),
        data.url(),
        data.country(),
        data.contact(),
        data.types(),
        data.dataCategories(),
        data.orderOfMagnitude(),
        data.size(),
        data.numberOfDonors(),
        data.materials(),
        data.storageTemperatures(),
        data.sex(),
        data.ageLow(),
        data.ageHigh(),
        data.ageUnit());
  }
}
