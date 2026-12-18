package eu.bbmri_eric.portal.collection;

import static eu.bbmri_eric.portal.collection.CollectionFixtures.BIOBANK;
import static eu.bbmri_eric.portal.collection.CollectionFixtures.CODE_LISTS;
import static eu.bbmri_eric.portal.collection.CollectionFixtures.DNA;
import static eu.bbmri_eric.portal.collection.CollectionFixtures.OTHER_BIOBANK;
import static eu.bbmri_eric.portal.collection.CollectionFixtures.SERUM;
import static eu.bbmri_eric.portal.collection.CollectionFixtures.data;
import static eu.bbmri_eric.portal.collection.CollectionFixtures.directory;
import static eu.bbmri_eric.portal.collection.CollectionFixtures.renamed;
import static eu.bbmri_eric.portal.collection.CollectionFixtures.update;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import eu.bbmri_eric.portal.TestcontainersConfiguration;
import eu.bbmri_eric.portal.collection.CollectionViews.Detail;
import eu.bbmri_eric.portal.setting.SettingService;
import eu.bbmri_eric.portal.setting.Settings;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.context.annotation.Import;
import tools.jackson.databind.json.JsonMapper;

@DataJpaTest
@Import(TestcontainersConfiguration.class)
class CollectionServiceIT {

  private static final String SUBJECT = "jana@lifescience-ri.eu";
  private static final String USER = "Jana Nováková";

  @Autowired CollectionRepository collections;
  @Autowired CollectionChangeRepository changes;

  private final SettingService settings = mock(SettingService.class);
  private final ApplicationEventPublisher events = mock(ApplicationEventPublisher.class);
  private CollectionService service;

  @BeforeEach
  void setUp() {
    changes.deleteAll();
    collections.deleteAll();
    useBiobank(BIOBANK);
    service =
        new CollectionService(
            collections, changes, new CollectionJson(new JsonMapper()), settings, events);
  }

  private void useBiobank(String biobankId) {
    when(settings.get())
        .thenReturn(
            new Settings(
                "Test Biobank",
                biobankId,
                "https://directory.example.org/graphql",
                10,
                true,
                "https://login.example.org",
                "biobank-portal",
                "openid"));
  }

  @Test
  void importsTheCollectionsOfTheBiobank() {
    service.applyImport(
        BIOBANK,
        List.of(
            directory(SERUM, data("Serum")),
            directory(DNA, data("DNA")),
            new DirectoryCollection(
                OTHER_BIOBANK + ":collection:X", OTHER_BIOBANK, null, false, data("X"))));

    assertThat(service.list())
        .extracting(CollectionViews.Summary::id, CollectionViews.Summary::status)
        .containsExactly(
            org.assertj.core.groups.Tuple.tuple(DNA, CollectionStatus.SYNCED),
            org.assertj.core.groups.Tuple.tuple(SERUM, CollectionStatus.SYNCED));
    verify(events).publishEvent(new CollectionsChangedEvent(BIOBANK));
  }

  @Test
  void editsACollectionAndRecordsTheChange() {
    service.applyImport(BIOBANK, List.of(directory(SERUM, data("Serum"))));
    Detail loaded = service.get(SERUM);

    Detail edited =
        service.update(
            SERUM,
            update(loaded.version(), renamed(data("Serum"), "Human serum")),
            CODE_LISTS,
            SUBJECT,
            USER);

    assertThat(edited.status()).isEqualTo(CollectionStatus.EDITED);
    assertThat(edited.local().name()).isEqualTo("Human serum");
    assertThat(edited.directory().name()).isEqualTo("Serum");
    assertThat(edited.editedBy()).isEqualTo(USER);
    assertThat(edited.version()).isGreaterThan(loaded.version());
    assertThat(edited.history())
        .singleElement()
        .satisfies(
            entry -> {
              assertThat(entry.action()).isEqualTo("EDIT");
              assertThat(entry.changedBy()).isEqualTo(USER);
              assertThat(entry.changes())
                  .containsOnlyKeys("name")
                  .containsEntry("name", new FieldChange("Serum", "Human serum"));
            });
    assertThat(changes.findAll())
        .singleElement()
        .extracting(CollectionChange::getChangedBy)
        .isEqualTo(SUBJECT);
  }

  @Test
  void rejectsAnEditBasedOnAnOldVersion() {
    service.applyImport(BIOBANK, List.of(directory(SERUM, data("Serum"))));
    long version = service.get(SERUM).version();
    service.update(
        SERUM, update(version, renamed(data("Serum"), "First")), CODE_LISTS, SUBJECT, USER);

    assertThatThrownBy(
            () ->
                service.update(
                    SERUM,
                    update(version, renamed(data("Serum"), "Second")),
                    CODE_LISTS,
                    SUBJECT,
                    USER))
        .isInstanceOf(StaleCollectionException.class);
  }

  @Test
  void doesNotFindCollectionsOfAnotherBiobank() {
    useBiobank(OTHER_BIOBANK);
    service.applyImport(
        OTHER_BIOBANK,
        List.of(
            new DirectoryCollection(
                OTHER_BIOBANK + ":collection:X", OTHER_BIOBANK, null, false, data("X"))));
    useBiobank(BIOBANK);

    assertThat(service.list()).isEmpty();
    assertThatThrownBy(() -> service.get(OTHER_BIOBANK + ":collection:X"))
        .isInstanceOf(CollectionNotFoundException.class);
    assertThatThrownBy(
            () ->
                service.update(
                    OTHER_BIOBANK + ":collection:X",
                    update(0, data("X")),
                    CODE_LISTS,
                    SUBJECT,
                    USER))
        .isInstanceOf(CollectionNotFoundException.class);
  }

  @Test
  void flagsAConflictWhenTheDirectoryChangesAfterAnEdit() {
    service.applyImport(BIOBANK, List.of(directory(SERUM, data("Serum"))));
    service.update(
        SERUM,
        update(service.get(SERUM).version(), renamed(data("Serum"), "Local")),
        CODE_LISTS,
        SUBJECT,
        USER);

    service.applyImport(BIOBANK, List.of(directory(SERUM, renamed(data("Serum"), "Remote"))));

    Detail conflict = service.get(SERUM);
    assertThat(conflict.status()).isEqualTo(CollectionStatus.CONFLICT);
    assertThat(conflict.local().name()).isEqualTo("Local");
    assertThat(conflict.directory().name()).isEqualTo("Remote");

    Detail resolved =
        service.update(
            SERUM,
            update(conflict.version(), renamed(data("Serum"), "Local")),
            CODE_LISTS,
            SUBJECT,
            USER);
    assertThat(resolved.status()).isEqualTo(CollectionStatus.EDITED);
  }

  @Test
  void dropsTheEditOnceTheDirectoryHasTheSameValues() {
    service.applyImport(BIOBANK, List.of(directory(SERUM, data("Serum"))));
    service.update(
        SERUM,
        update(service.get(SERUM).version(), renamed(data("Serum"), "Human serum")),
        CODE_LISTS,
        SUBJECT,
        USER);

    service.applyImport(BIOBANK, List.of(directory(SERUM, renamed(data("Serum"), "Human serum"))));

    Detail synced = service.get(SERUM);
    assertThat(synced.status()).isEqualTo(CollectionStatus.SYNCED);
    assertThat(synced.local()).isNull();
  }

  @Test
  void savingTheDirectoryValuesClearsTheEdit() {
    service.applyImport(BIOBANK, List.of(directory(SERUM, data("Serum"))));
    Detail edited =
        service.update(
            SERUM,
            update(service.get(SERUM).version(), renamed(data("Serum"), "Changed")),
            CODE_LISTS,
            SUBJECT,
            USER);

    Detail reverted =
        service.update(SERUM, update(edited.version(), data("Serum")), CODE_LISTS, SUBJECT, USER);

    assertThat(reverted.status()).isEqualTo(CollectionStatus.SYNCED);
    assertThat(reverted.history()).hasSize(2);
  }

  @Test
  void discardsAnEdit() {
    service.applyImport(BIOBANK, List.of(directory(SERUM, data("Serum"))));
    Detail edited =
        service.update(
            SERUM,
            update(service.get(SERUM).version(), renamed(data("Serum"), "Changed")),
            CODE_LISTS,
            SUBJECT,
            USER);

    Detail discarded = service.discardEdit(SERUM, edited.version(), SUBJECT, USER);

    assertThat(discarded.status()).isEqualTo(CollectionStatus.SYNCED);
    assertThat(discarded.history().getFirst().action()).isEqualTo("DISCARD");
    assertThat(discarded.history().getFirst().changes())
        .containsEntry("name", new FieldChange("Changed", "Serum"));
  }

  @Test
  void marksCollectionsThatLeftTheDirectory() {
    service.applyImport(
        BIOBANK, List.of(directory(SERUM, data("Serum")), directory(DNA, data("DNA"))));

    service.applyImport(BIOBANK, List.of(directory(DNA, data("DNA"))));

    assertThat(service.get(SERUM).status()).isEqualTo(CollectionStatus.REMOVED);
    assertThat(service.exportable()).extracting(ExportedCollection::id).containsExactly(DNA);
  }

  @Test
  void exportsEditedValuesAndSkipsWithdrawnCollections() {
    service.applyImport(
        BIOBANK,
        List.of(
            directory(SERUM, data("Serum")),
            new DirectoryCollection(DNA, BIOBANK, null, true, data("DNA"))));
    service.update(
        SERUM,
        update(service.get(SERUM).version(), renamed(data("Serum"), "Human serum")),
        CODE_LISTS,
        SUBJECT,
        USER);

    assertThat(service.exportable())
        .singleElement()
        .satisfies(
            collection -> {
              assertThat(collection.id()).isEqualTo(SERUM);
              assertThat(collection.data().name()).isEqualTo("Human serum");
            });
    verify(events, atLeastOnce()).publishEvent(any(CollectionsChangedEvent.class));
  }

  @Test
  void createsACollectionInThePortal() {
    Detail created = service.create(create("Plasma", data("Plasma")), CODE_LISTS, SUBJECT, USER);

    assertThat(created.id()).isEqualTo(BIOBANK + ":collection:Plasma");
    assertThat(created.status()).isEqualTo(CollectionStatus.NEW);
    assertThat(created.directory()).isNull();
    assertThat(created.local().name()).isEqualTo("Plasma");
    assertThat(created.history())
        .singleElement()
        .satisfies(entry -> assertThat(entry.action()).isEqualTo("CREATE"));
    assertThat(service.exportable())
        .extracting(ExportedCollection::id)
        .containsExactly(created.id());
  }

  @Test
  void rejectsADuplicateOrMalformedId() {
    service.applyImport(BIOBANK, List.of(directory(SERUM, data("Serum"))));

    assertThatThrownBy(() -> service.create(create("Serum", data("X")), CODE_LISTS, SUBJECT, USER))
        .isInstanceOfSatisfying(
            InvalidCollectionException.class,
            e -> assertThat(e.errors()).containsOnlyKeys("idSuffix"));
    assertThatThrownBy(() -> service.create(create("a b", data("X")), CODE_LISTS, SUBJECT, USER))
        .isInstanceOfSatisfying(
            InvalidCollectionException.class,
            e -> assertThat(e.errors()).containsOnlyKeys("idSuffix"));
  }

  @Test
  void keepsACreatedCollectionWhenTheImportDoesNotFindIt() {
    Detail created = service.create(create("Plasma", data("Plasma")), CODE_LISTS, SUBJECT, USER);

    service.applyImport(BIOBANK, List.of(directory(SERUM, data("Serum"))));

    assertThat(service.get(created.id()).status()).isEqualTo(CollectionStatus.NEW);
    assertThatThrownBy(() -> service.discardEdit(created.id(), created.version(), SUBJECT, USER))
        .isInstanceOf(CollectionActionException.class);
  }

  @Test
  void turnsACreatedCollectionIntoAnEditOnceItAppearsInTheDirectory() {
    Detail created = service.create(create("Plasma", data("Plasma")), CODE_LISTS, SUBJECT, USER);

    service.applyImport(BIOBANK, List.of(directory(created.id(), data("Blood plasma"))));

    Detail imported = service.get(created.id());
    assertThat(imported.status()).isEqualTo(CollectionStatus.EDITED);
    assertThat(imported.local().name()).isEqualTo("Plasma");
    assertThat(imported.directory().name()).isEqualTo("Blood plasma");
  }

  @Test
  void withdrawsAndRestoresACollection() {
    service.applyImport(BIOBANK, List.of(directory(SERUM, data("Serum"))));

    Detail withdrawn = service.withdraw(SERUM, service.get(SERUM).version(), SUBJECT, USER);

    assertThat(withdrawn.withdrawn()).isTrue();
    assertThat(withdrawn.withdrawnLocally()).isTrue();
    assertThat(withdrawn.withdrawnInDirectory()).isFalse();
    assertThat(service.exportable()).isEmpty();
    assertThat(service.list())
        .singleElement()
        .extracting(CollectionViews.Summary::withdrawn)
        .isEqualTo(true);
    assertThatThrownBy(() -> service.withdraw(SERUM, withdrawn.version(), SUBJECT, USER))
        .isInstanceOf(CollectionActionException.class);

    Detail restored = service.restore(SERUM, withdrawn.version(), SUBJECT, USER);

    assertThat(restored.withdrawn()).isFalse();
    assertThat(service.exportable()).extracting(ExportedCollection::id).containsExactly(SERUM);
    assertThat(restored.history())
        .extracting(CollectionViews.HistoryEntry::action)
        .containsExactlyInAnyOrder("WITHDRAW", "RESTORE");
  }

  @Test
  void cannotRestoreACollectionWithdrawnInTheDirectory() {
    service.applyImport(
        BIOBANK, List.of(new DirectoryCollection(SERUM, BIOBANK, null, true, data("Serum"))));

    Detail loaded = service.get(SERUM);

    assertThat(loaded.withdrawnInDirectory()).isTrue();
    assertThatThrownBy(() -> service.restore(SERUM, loaded.version(), SUBJECT, USER))
        .isInstanceOf(CollectionActionException.class);
    assertThatThrownBy(() -> service.withdraw(SERUM, loaded.version(), SUBJECT, USER))
        .isInstanceOf(CollectionActionException.class);
  }

  private static CollectionCreate create(String idSuffix, CollectionData data) {
    CollectionUpdate fields = update(0, data);
    return new CollectionCreate(
        idSuffix,
        fields.name(),
        fields.acronym(),
        fields.description(),
        fields.url(),
        fields.country(),
        fields.contactId(),
        fields.types(),
        fields.dataCategories(),
        fields.orderOfMagnitude(),
        fields.size(),
        fields.numberOfDonors(),
        fields.materials(),
        fields.storageTemperatures(),
        fields.sex(),
        fields.ageLow(),
        fields.ageHigh(),
        fields.ageUnit());
  }
}
