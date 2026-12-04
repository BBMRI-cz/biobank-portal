package eu.bbmri_eric.portal.biobank;

import eu.bbmri_eric.portal.setting.SettingService;
import eu.bbmri_eric.portal.setting.Settings;
import eu.bbmri_eric.portal.setting.SettingsUpdatedEvent;
import java.net.URI;
import java.time.Clock;
import java.time.Instant;
import java.util.Optional;
import org.jspecify.annotations.NonNull;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionalEventListener;
import org.springframework.web.client.RestClientException;

@Component
public class BiobankDirectoryCheck implements ApplicationRunner {

  private static final Logger log = LoggerFactory.getLogger(BiobankDirectoryCheck.class);

  private final SettingService settings;
  private final DirectoryClient client;
  private final Clock clock;
  private volatile DirectoryCheckResult result =
      new DirectoryCheckResult(DirectoryStatus.UNVERIFIED, null);

  @Autowired
  BiobankDirectoryCheck(SettingService settings, DirectoryClient client) {
    this(settings, client, Clock.systemUTC());
  }

  BiobankDirectoryCheck(SettingService settings, DirectoryClient client, Clock clock) {
    this.settings = settings;
    this.client = client;
    this.clock = clock;
  }

  public DirectoryStatus status() {
    return result.status();
  }

  public DirectoryCheckResult result() {
    return result;
  }

  @Override
  public void run(@NonNull ApplicationArguments args) {
    check();
  }

  @TransactionalEventListener(fallbackExecution = true)
  void onSettingsUpdated(SettingsUpdatedEvent event) {
    check();
  }

  public synchronized DirectoryStatus check() {
    result = new DirectoryCheckResult(DirectoryStatus.UNVERIFIED, null);
    Settings current = settings.get();
    String id = current.biobankDirectoryId();
    if (!current.directoryVerifyBiobank()) {
      log.info("Skipping the Directory check for biobank {}", id);
      return result.status();
    }
    DirectoryStatus status = verify(current);
    result = new DirectoryCheckResult(status, Instant.now(clock));
    return status;
  }

  private DirectoryStatus verify(Settings current) {
    String id = current.biobankDirectoryId();
    Optional<URI> directory = current.directoryUri();
    if (directory.isEmpty()) {
      log.warn(
          "Could not verify biobank {}: the Directory URL {} is not a valid http(s) URL",
          id,
          current.directoryUrl());
      return DirectoryStatus.UNVERIFIED;
    }
    boolean exists;
    try {
      exists = client.biobankExists(directory.get(), current.directoryTimeout(), id);
    } catch (RestClientException e) {
      log.warn(
          "Could not verify biobank {} in the Directory at {}: {}",
          id,
          current.directoryUrl(),
          e.getMessage());
      return DirectoryStatus.UNVERIFIED;
    }
    if (exists) {
      log.info("Biobank {} found in the Directory", id);
      return DirectoryStatus.FOUND;
    }
    log.warn(
        "Biobank {} does not exist in the Directory at {}. Check the biobank settings.",
        id,
        current.directoryUrl());
    return DirectoryStatus.NOT_FOUND;
  }
}
