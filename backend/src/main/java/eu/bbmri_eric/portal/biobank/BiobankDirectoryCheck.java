package eu.bbmri_eric.portal.biobank;

import eu.bbmri_eric.portal.setting.SettingService;
import eu.bbmri_eric.portal.setting.Settings;
import eu.bbmri_eric.portal.setting.SettingsUpdatedEvent;
import java.net.URI;
import java.util.Optional;
import org.jspecify.annotations.NonNull;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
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
  private volatile DirectoryStatus status = DirectoryStatus.UNVERIFIED;

  BiobankDirectoryCheck(SettingService settings, DirectoryClient client) {
    this.settings = settings;
    this.client = client;
  }

  public DirectoryStatus status() {
    return status;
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
    status = DirectoryStatus.UNVERIFIED;
    Settings current = settings.get();
    String id = current.biobankDirectoryId();
    if (!current.directoryVerifyBiobank()) {
      log.info("Skipping the Directory check for biobank {}", id);
      return status;
    }
    Optional<URI> directory = current.directoryUri();
    if (directory.isEmpty()) {
      log.warn(
          "Could not verify biobank {}: the Directory URL {} is not a valid http(s) URL",
          id,
          current.directoryUrl());
      return status;
    }
    try {
      status =
          client.biobankExists(directory.get(), current.directoryTimeout(), id)
              ? DirectoryStatus.FOUND
              : DirectoryStatus.NOT_FOUND;
    } catch (RestClientException e) {
      log.warn(
          "Could not verify biobank {} in the Directory at {}: {}",
          id,
          current.directoryUrl(),
          e.getMessage());
      return status;
    }
    if (status == DirectoryStatus.FOUND) {
      log.info("Biobank {} found in the Directory", id);
    } else {
      log.warn(
          "Biobank {} does not exist in the Directory at {}. Check the biobank settings.",
          id,
          current.directoryUrl());
    }
    return status;
  }
}
