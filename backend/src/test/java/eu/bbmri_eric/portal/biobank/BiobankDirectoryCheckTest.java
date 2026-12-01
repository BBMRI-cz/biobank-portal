package eu.bbmri_eric.portal.biobank;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import eu.bbmri_eric.portal.setting.SettingService;
import eu.bbmri_eric.portal.setting.Settings;
import eu.bbmri_eric.portal.setting.SettingsUpdatedEvent;
import java.net.URI;
import java.time.Duration;
import org.junit.jupiter.api.Test;
import org.springframework.web.client.ResourceAccessException;

class BiobankDirectoryCheckTest {

  private static final String ID = "bbmri-eric:ID:CZ_MMCI";
  private static final String URL = "https://directory.example.org/graphql";
  private static final URI DIRECTORY = URI.create(URL);
  private static final Duration TIMEOUT = Duration.ofSeconds(1);

  private final SettingService settings = mock(SettingService.class);
  private final DirectoryClient client = mock(DirectoryClient.class);

  private static Settings settings(String id, boolean verify) {
    return new Settings(
        "Test Biobank", id, URL, 1, verify, "https://login.example.org", "portal", "openid");
  }

  private BiobankDirectoryCheck check(boolean verify) {
    when(settings.get()).thenReturn(settings(ID, verify));
    return new BiobankDirectoryCheck(settings, client);
  }

  @Test
  void isUnverifiedBeforeTheCheckRuns() {
    assertThat(check(true).status()).isEqualTo(DirectoryStatus.UNVERIFIED);
  }

  @Test
  void reportsFoundBiobank() {
    when(client.biobankExists(DIRECTORY, TIMEOUT, ID)).thenReturn(true);
    BiobankDirectoryCheck check = check(true);

    check.run(null);

    assertThat(check.status()).isEqualTo(DirectoryStatus.FOUND);
  }

  @Test
  void reportsMissingBiobankWithoutFailing() {
    when(client.biobankExists(DIRECTORY, TIMEOUT, ID)).thenReturn(false);
    BiobankDirectoryCheck check = check(true);

    check.run(null);

    assertThat(check.status()).isEqualTo(DirectoryStatus.NOT_FOUND);
  }

  @Test
  void staysUnverifiedWhenDirectoryIsUnreachable() {
    when(client.biobankExists(DIRECTORY, TIMEOUT, ID))
        .thenThrow(new ResourceAccessException("timeout"));
    BiobankDirectoryCheck check = check(true);

    check.run(null);

    assertThat(check.status()).isEqualTo(DirectoryStatus.UNVERIFIED);
  }

  @Test
  void staysUnverifiedWhenTheStoredUrlIsInvalid() {
    when(settings.get())
        .thenReturn(
            new Settings(
                "Test Biobank",
                ID,
                "https://[",
                1,
                true,
                "https://login.example.org",
                "portal",
                "openid"));
    BiobankDirectoryCheck check = new BiobankDirectoryCheck(settings, client);

    check.run(null);

    verifyNoInteractions(client);
    assertThat(check.status()).isEqualTo(DirectoryStatus.UNVERIFIED);
  }

  @Test
  void skipsCheckWhenDisabled() {
    BiobankDirectoryCheck check = check(false);

    check.run(null);

    verifyNoInteractions(client);
    assertThat(check.status()).isEqualTo(DirectoryStatus.UNVERIFIED);
  }

  @Test
  void checksAgainWhenSettingsChange() {
    String newId = "bbmri-eric:ID:CZ_OTHER";
    when(client.biobankExists(DIRECTORY, TIMEOUT, ID)).thenReturn(true);
    BiobankDirectoryCheck check = check(true);
    check.run(null);

    Settings updated = settings(newId, true);
    when(settings.get()).thenReturn(updated);
    when(client.biobankExists(DIRECTORY, TIMEOUT, newId)).thenReturn(false);
    check.onSettingsUpdated(new SettingsUpdatedEvent(updated));

    assertThat(check.status()).isEqualTo(DirectoryStatus.NOT_FOUND);
  }

  @Test
  void dropsThePreviousResultWhenTheNewCheckFails() {
    when(client.biobankExists(DIRECTORY, TIMEOUT, ID)).thenReturn(true);
    BiobankDirectoryCheck check = check(true);
    check.run(null);

    when(client.biobankExists(DIRECTORY, TIMEOUT, ID))
        .thenThrow(new ResourceAccessException("timeout"));
    check.check();

    assertThat(check.status()).isEqualTo(DirectoryStatus.UNVERIFIED);
  }
}
