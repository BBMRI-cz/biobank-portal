package eu.bbmri_eric.portal.setting;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

import eu.bbmri_eric.portal.TestcontainersConfiguration;
import java.net.URI;
import java.time.Duration;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.context.annotation.Import;
import tools.jackson.databind.json.JsonMapper;

@DataJpaTest
@Import(TestcontainersConfiguration.class)
class SettingServiceIT {

  private static final SettingProperties PROPERTIES =
      new SettingProperties(
          new SettingProperties.Biobank("Env Biobank", "bbmri-eric:ID:CZ_ENV"),
          new SettingProperties.Directory(
              URI.create("https://directory.example.org/graphql"), true, Duration.ofSeconds(10)),
          new SettingProperties.Oidc("https://login.example.org", "portal", "openid profile"));

  @Autowired SettingRepository repository;

  private final ApplicationEventPublisher events = mock(ApplicationEventPublisher.class);

  @BeforeEach
  void clear() {
    repository.deleteAll();
  }

  private SettingService service(SettingProperties properties) {
    SettingService service =
        new SettingService(repository, properties, JsonMapper.builder().build(), events);
    service.seed();
    return service;
  }

  @Test
  void seedsAnEmptyDatabaseFromConfiguration() {
    assertThat(service(PROPERTIES).get())
        .isEqualTo(
            new Settings(
                "Env Biobank",
                "bbmri-eric:ID:CZ_ENV",
                "https://directory.example.org/graphql",
                10,
                true,
                "https://login.example.org",
                "portal",
                "openid profile"));
  }

  @Test
  void keepsSavedSettingsOverConfiguration() {
    Settings saved =
        service(PROPERTIES)
            .update(
                new Settings(
                    "Saved Biobank",
                    "bbmri-eric:ID:CZ_SAVED",
                    "https://directory.example.org/graphql",
                    5,
                    false,
                    "https://login.example.org",
                    "portal",
                    "openid"));

    assertThat(service(PROPERTIES).get()).isEqualTo(saved);
  }

  @Test
  void publishesAnEventAfterUpdate() {
    SettingService service = service(PROPERTIES);
    Settings updated = service.get();

    service.update(updated);

    verify(events).publishEvent(new SettingsUpdatedEvent(updated));
  }

  @Test
  void refusesToStartWithoutRequiredSettings() {
    SettingProperties empty =
        new SettingProperties(
            new SettingProperties.Biobank(null, null),
            PROPERTIES.directory(),
            new SettingProperties.Oidc(null, null, "openid"));

    assertThatThrownBy(() -> service(empty))
        .isInstanceOf(IllegalStateException.class)
        .hasMessageContaining("PORTAL_BIOBANK_NAME")
        .hasMessageContaining("PORTAL_BIOBANK_DIRECTORY_ID")
        .hasMessageContaining("PORTAL_OIDC_AUTHORITY")
        .hasMessageContaining("PORTAL_OIDC_CLIENT_ID");
  }
}
