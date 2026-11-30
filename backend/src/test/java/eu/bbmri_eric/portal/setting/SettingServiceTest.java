package eu.bbmri_eric.portal.setting;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.tuple;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.net.URI;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.context.ApplicationEventPublisher;
import tools.jackson.databind.json.JsonMapper;

class SettingServiceTest {

  private static final SettingProperties PROPERTIES =
      new SettingProperties(
          new SettingProperties.Biobank("Env Biobank", "bbmri-eric:ID:CZ_ENV"),
          new SettingProperties.Directory(
              URI.create("https://directory.example.org/graphql"), true, Duration.ofSeconds(10)),
          new SettingProperties.Oidc("https://login.example.org", "portal", "openid profile"));

  private static final Settings ENV_SETTINGS =
      new Settings(
          "Env Biobank",
          "bbmri-eric:ID:CZ_ENV",
          "https://directory.example.org/graphql",
          10,
          true,
          "https://login.example.org",
          "portal",
          "openid profile");

  private final List<Setting> rows = new ArrayList<>();
  private final SettingRepository repository = mock(SettingRepository.class);
  private final ApplicationEventPublisher events = mock(ApplicationEventPublisher.class);

  @BeforeEach
  void inMemoryRepository() {
    when(repository.findAll()).thenAnswer(invocation -> List.copyOf(rows));
    when(repository.findById(any()))
        .thenAnswer(
            invocation ->
                rows.stream()
                    .filter(row -> row.getName().equals(invocation.getArgument(0)))
                    .findFirst());
    when(repository.save(any()))
        .thenAnswer(
            invocation -> {
              Setting setting = invocation.getArgument(0);
              rows.add(setting);
              return setting;
            });
  }

  private SettingService service(SettingProperties properties) {
    SettingService service =
        new SettingService(repository, properties, JsonMapper.builder().build(), events);
    service.seed();
    return service;
  }

  @Test
  void seedsFromConfigurationAndMapsTypedValues() {
    assertThat(service(PROPERTIES).get()).isEqualTo(ENV_SETTINGS);
    assertThat(rows)
        .extracting(Setting::getName, Setting::getValue)
        .contains(tuple("directoryTimeoutSeconds", "10"), tuple("directoryVerifyBiobank", "true"));
  }

  @Test
  void keepsStoredValuesOverConfiguration() {
    rows.add(new Setting("biobankName", "Saved Biobank"));

    assertThat(service(PROPERTIES).get().biobankName()).isEqualTo("Saved Biobank");
  }

  @Test
  void updatesEveryValueAndPublishesAnEvent() {
    SettingService service = service(PROPERTIES);
    Settings changed =
        new Settings(
            "Saved Biobank",
            "bbmri-eric:ID:CZ_SAVED",
            "https://directory.example.org/graphql",
            5,
            false,
            "https://login.example.org",
            "portal",
            "openid");

    assertThat(service.update(changed)).isEqualTo(changed);
    verify(events).publishEvent(new SettingsUpdatedEvent(changed));
  }

  @Test
  void refusesToStartWithoutRequiredSettings() {
    SettingProperties empty =
        new SettingProperties(
            new SettingProperties.Biobank(null, null),
            PROPERTIES.directory(),
            new SettingProperties.Oidc(null, " ", "openid"));

    assertThatThrownBy(() -> service(empty))
        .isInstanceOf(IllegalStateException.class)
        .hasMessageContaining("PORTAL_BIOBANK_NAME")
        .hasMessageContaining("PORTAL_BIOBANK_DIRECTORY_ID")
        .hasMessageContaining("PORTAL_OIDC_AUTHORITY")
        .hasMessageContaining("PORTAL_OIDC_CLIENT_ID");
    verify(repository, never()).save(any());
  }

  @Test
  void findsNothingMissingWhenAllRequiredValuesAreStored() {
    rows.add(new Setting("biobankName", "Saved"));
    rows.add(new Setting("biobankDirectoryId", "bbmri-eric:ID:CZ_SAVED"));
    rows.add(new Setting("oidcAuthority", "https://login.example.org"));
    rows.add(new Setting("oidcClientId", "portal"));
    SettingProperties empty =
        new SettingProperties(
            new SettingProperties.Biobank(null, null),
            PROPERTIES.directory(),
            new SettingProperties.Oidc(null, null, "openid"));

    assertThat(service(empty).get().biobankDirectoryId()).isEqualTo("bbmri-eric:ID:CZ_SAVED");
    assertThat(rows).hasSize(8);
  }
}
