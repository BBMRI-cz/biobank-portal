package eu.bbmri_eric.portal.collection;

import eu.bbmri_eric.portal.setting.SettingService;
import eu.bbmri_eric.portal.setting.SettingsUpdatedEvent;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import org.jspecify.annotations.NonNull;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionalEventListener;

@Component
public class CollectionImporter implements ApplicationRunner {

  private static final Logger log = LoggerFactory.getLogger(CollectionImporter.class);

  private final CollectionDirectory directory;
  private final CollectionService service;
  private final SettingService settings;
  private final CollectionProperties properties;
  private final Clock clock;
  private volatile ImportResult lastResult;

  @Autowired
  CollectionImporter(
      CollectionDirectory directory,
      CollectionService service,
      SettingService settings,
      CollectionProperties properties) {
    this(directory, service, settings, properties, Clock.systemUTC());
  }

  CollectionImporter(
      CollectionDirectory directory,
      CollectionService service,
      SettingService settings,
      CollectionProperties properties,
      Clock clock) {
    this.directory = directory;
    this.service = service;
    this.settings = settings;
    this.properties = properties;
    this.clock = clock;
  }

  public ImportResult lastResult() {
    return lastResult;
  }

  @Override
  public void run(@NonNull ApplicationArguments args) {
    if (properties.importOnStartup()) {
      importCollections();
    }
  }

  @Scheduled(
      initialDelayString = "${portal.collections.import-interval:1h}",
      fixedDelayString = "${portal.collections.import-interval:1h}")
  void scheduledImport() {
    importCollections();
  }

  @TransactionalEventListener(fallbackExecution = true)
  void onSettingsUpdated(SettingsUpdatedEvent event) {
    directory.evictCodeLists();
    importCollections();
  }

  public synchronized ImportResult importCollections() {
    String biobankId = settings.get().biobankDirectoryId();
    Instant at = Instant.now(clock);
    try {
      List<DirectoryCollection> collections = directory.collections();
      service.applyImport(biobankId, collections);
      directory.evictCodeLists();
      log.info("Imported {} collections of {} from the Directory", collections.size(), biobankId);
      lastResult = new ImportResult(at, true, collections.size(), null);
    } catch (DirectoryUnavailableException e) {
      log.warn("Could not import the collections of {}: {}", biobankId, e.getMessage());
      lastResult = new ImportResult(at, false, 0, e.getMessage());
    }
    return lastResult;
  }

  public record ImportResult(Instant at, boolean successful, int count, String error) {}
}
