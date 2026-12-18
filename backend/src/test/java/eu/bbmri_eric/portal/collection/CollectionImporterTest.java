package eu.bbmri_eric.portal.collection;

import static eu.bbmri_eric.portal.collection.CollectionFixtures.BIOBANK;
import static eu.bbmri_eric.portal.collection.CollectionFixtures.SERUM;
import static eu.bbmri_eric.portal.collection.CollectionFixtures.data;
import static eu.bbmri_eric.portal.collection.CollectionFixtures.directory;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import eu.bbmri_eric.portal.setting.SettingService;
import eu.bbmri_eric.portal.setting.Settings;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class CollectionImporterTest {

  private static final Instant NOW = Instant.parse("2026-12-09T10:00:00Z");

  private final CollectionDirectory directory = mock(CollectionDirectory.class);
  private final CollectionService service = mock(CollectionService.class);
  private final SettingService settings = mock(SettingService.class);

  @BeforeEach
  void setUp() {
    when(settings.get())
        .thenReturn(
            new Settings(
                "Test Biobank",
                BIOBANK,
                "https://directory.example.org/graphql",
                5,
                true,
                "https://login.example.org",
                "biobank-portal",
                "openid"));
  }

  private CollectionImporter importer(boolean importOnStartup) {
    return new CollectionImporter(
        directory,
        service,
        settings,
        new CollectionProperties(importOnStartup, Duration.ofHours(1), null),
        Clock.fixed(NOW, ZoneOffset.UTC));
  }

  @Test
  void importsTheCollectionsFromTheDirectory() {
    List<DirectoryCollection> collections = List.of(directory(SERUM, data("Serum")));
    when(directory.collections()).thenReturn(collections);

    CollectionImporter.ImportResult result = importer(true).importCollections();

    verify(service).applyImport(BIOBANK, collections);
    assertThat(result).isEqualTo(new CollectionImporter.ImportResult(NOW, true, 1, null));
  }

  @Test
  void keepsTheStoredCollectionsWhenTheDirectoryIsUnreachable() {
    when(directory.collections())
        .thenThrow(new DirectoryUnavailableException("Directory down", null));

    CollectionImporter importer = importer(true);
    importer.importCollections();

    verifyNoInteractions(service);
    assertThat(importer.lastResult().successful()).isFalse();
    assertThat(importer.lastResult().error()).isEqualTo("Directory down");
  }

  @Test
  void skipsTheStartupImportWhenDisabled() {
    importer(false).run(null);

    verifyNoInteractions(directory, service);
  }
}
