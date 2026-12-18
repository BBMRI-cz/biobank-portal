package eu.bbmri_eric.portal.collection;

import static eu.bbmri_eric.portal.collection.CollectionFixtures.CODE_LISTS;
import static eu.bbmri_eric.portal.collection.CollectionFixtures.PETR;
import static eu.bbmri_eric.portal.collection.CollectionFixtures.data;
import static eu.bbmri_eric.portal.collection.CollectionFixtures.update;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowableOfType;

import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class CollectionValidatorTest {

  @Test
  void acceptsAValidCollectionAndResolvesTheContact() {
    CollectionUpdate valid =
        new CollectionUpdate(
            1L,
            "  Serum  ",
            " ",
            "Serum samples",
            "https://example.org/serum",
            "CZ",
            PETR.id(),
            List.of("SAMPLE", "CASE_CONTROL"),
            List.of("Biological samples"),
            "2",
            250,
            120,
            List.of("SERUM"),
            List.of("temperatureLN"),
            List.of("MALE", "FEMALE"),
            18,
            90,
            "YEAR");

    CollectionData data = CollectionValidator.validate(valid, CODE_LISTS);

    assertThat(data.name()).isEqualTo("Serum");
    assertThat(data.acronym()).isNull();
    assertThat(data.contact()).isEqualTo(PETR);
    assertThat(data.types()).containsExactly("CASE_CONTROL", "SAMPLE");
    assertThat(data.sex()).containsExactly("FEMALE", "MALE");
  }

  @Test
  void reportsEveryMissingRequiredField() {
    CollectionUpdate empty =
        new CollectionUpdate(
            1L, " ", null, "", null, null, null, List.of(), null, null, null, null, null, null,
            null, null, null, null);

    InvalidCollectionException error =
        catchThrowableOfType(
            InvalidCollectionException.class,
            () -> CollectionValidator.validate(empty, CODE_LISTS));

    assertThat(error.errors())
        .containsOnlyKeys(
            "name",
            "description",
            "country",
            "contactId",
            "types",
            "dataCategories",
            "orderOfMagnitude");
  }

  @Test
  void rejectsCodesOutsideTheDirectoryCodeLists() {
    CollectionData data = data("Serum");
    CollectionUpdate unknown =
        new CollectionUpdate(
            1L,
            data.name(),
            null,
            data.description(),
            "ftp://example.org",
            "XX",
            "bbmri-eric:contactID:CZ_OTHER",
            List.of("SAMPLE", "MADE_UP"),
            List.of("Biological samples"),
            "9",
            null,
            -1,
            List.of("BLOOD"),
            List.of("cold"),
            List.of("ANY"),
            null,
            null,
            "CENTURY");

    InvalidCollectionException error =
        catchThrowableOfType(
            InvalidCollectionException.class,
            () -> CollectionValidator.validate(unknown, CODE_LISTS));

    assertThat(error.errors())
        .containsOnlyKeys(
            "url",
            "country",
            "contactId",
            "types",
            "orderOfMagnitude",
            "numberOfDonors",
            "materials",
            "storageTemperatures",
            "sex",
            "ageUnit");
    assertThat(error.errors().get("types")).endsWith("MADE_UP");
  }

  @Test
  void checksTheAgeRange() {
    CollectionData data = data("Serum");
    CollectionUpdate withoutUnit =
        new CollectionUpdate(
            1L,
            data.name(),
            null,
            data.description(),
            null,
            "CZ",
            CollectionFixtures.EVA.id(),
            data.types(),
            data.dataCategories(),
            "2",
            null,
            null,
            null,
            null,
            null,
            60,
            18,
            null);

    InvalidCollectionException error =
        catchThrowableOfType(
            InvalidCollectionException.class,
            () -> CollectionValidator.validate(withoutUnit, CODE_LISTS));

    assertThat(error.errors()).containsOnlyKeys("ageUnit", "ageHigh");
  }

  @Test
  void rejectsASizeOutsideTheOrderOfMagnitude() {
    CollectionData data = data("Serum");
    CollectionUpdate tooSmall =
        new CollectionUpdate(
            1L,
            data.name(),
            null,
            data.description(),
            null,
            "CZ",
            CollectionFixtures.EVA.id(),
            data.types(),
            data.dataCategories(),
            "2",
            42,
            null,
            null,
            null,
            null,
            null,
            null,
            null);

    InvalidCollectionException error =
        catchThrowableOfType(
            InvalidCollectionException.class,
            () -> CollectionValidator.validate(tooSmall, CODE_LISTS));

    assertThat(error.errors()).containsOnlyKeys("size");
  }

  @ParameterizedTest
  @CsvSource({"0,0,true", "9,0,true", "10,1,true", "99,1,true", "100,2,true", "100,1,false"})
  void matchesSizesToOrdersOfMagnitude(int size, String magnitude, boolean matches) {
    assertThat(CollectionValidator.matchesMagnitude(size, magnitude)).isEqualTo(matches);
  }

  @Test
  void keepsTheDataOfAnUnchangedCollection() {
    CollectionData data = data("Serum");

    assertThat(CollectionValidator.validate(update(1, data), CODE_LISTS)).isEqualTo(data);
  }
}
