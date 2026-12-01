package eu.bbmri_eric.portal.setting;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.boot.validation.autoconfigure.ValidationAutoConfiguration;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.StandardEnvironment;
import org.springframework.core.env.SystemEnvironmentPropertySource;

class SettingPropertiesTest {

  private final ApplicationContextRunner runner =
      new ApplicationContextRunner()
          .withConfiguration(AutoConfigurations.of(ValidationAutoConfiguration.class))
          .withUserConfiguration(Config.class);

  @Test
  void bindsWithoutAnyPropertiesUsingDefaults() {
    runner.run(
        context -> {
          SettingProperties properties = context.getBean(SettingProperties.class);
          assertThat(properties.biobank().directoryId()).isNull();
          assertThat(properties.directory().timeout()).isEqualTo(Duration.ofSeconds(10));
          assertThat(properties.oidc().scope()).isEqualTo("openid profile email");
        });
  }

  @Test
  void bindsValidDirectoryId() {
    runner
        .withPropertyValues("portal.biobank.directory-id=bbmri-eric:ID:CZ_MMCI")
        .run(
            context ->
                assertThat(context.getBean(SettingProperties.class).biobank().directoryId())
                    .isEqualTo("bbmri-eric:ID:CZ_MMCI"));
  }

  @Test
  void bindsDocumentedEnvironmentVariables() {
    Map<String, Object> env =
        Map.of(
            "PORTAL_BIOBANK_NAME", "MMCI",
            "PORTAL_BIOBANK_DIRECTORY_ID", "bbmri-eric:ID:CZ_MMCI",
            "PORTAL_DIRECTORY_VERIFY_BIOBANK", "false",
            "PORTAL_OIDC_AUTHORITY", "https://login.bbmri-eric.eu",
            "PORTAL_OIDC_CLIENT_ID", "biobank-portal");
    runner
        .withInitializer(
            context ->
                context
                    .getEnvironment()
                    .getPropertySources()
                    .addFirst(
                        new SystemEnvironmentPropertySource(
                            StandardEnvironment.SYSTEM_ENVIRONMENT_PROPERTY_SOURCE_NAME, env)))
        .run(
            context -> {
              SettingProperties properties = context.getBean(SettingProperties.class);
              assertThat(properties.biobank().name()).isEqualTo("MMCI");
              assertThat(properties.biobank().directoryId()).isEqualTo("bbmri-eric:ID:CZ_MMCI");
              assertThat(properties.directory().verifyBiobank()).isFalse();
              assertThat(properties.oidc().authority()).isEqualTo("https://login.bbmri-eric.eu");
              assertThat(properties.oidc().clientId()).isEqualTo("biobank-portal");
            });
  }

  @ParameterizedTest
  @ValueSource(
      strings = {
        "CZ_MMCI",
        "bbmri-eric:ID:CZ_",
        "bbmri-eric:ID:AT_MUG",
        "bbmri-eric:ID:CZ_MMCI:collection:1",
        "bbmri-eric:ID:CZ_MM CI"
      })
  void failsWithMalformedDirectoryId(String directoryId) {
    runner
        .withPropertyValues("portal.biobank.directory-id=" + directoryId)
        .run(
            context ->
                assertThat(context)
                    .hasFailed()
                    .getFailure()
                    .rootCause()
                    .hasMessageContaining("directoryId"));
  }

  @ParameterizedTest
  @ValueSource(
      strings = {
        "portal.directory.url=https:///graphql",
        "portal.directory.url=ftp://directory.example.org",
        "portal.oidc.authority=https://["
      })
  void failsWithInvalidUrl(String property) {
    runner.withPropertyValues(property).run(context -> assertThat(context).hasFailed());
  }

  @Configuration(proxyBeanMethods = false)
  @EnableConfigurationProperties(SettingProperties.class)
  static class Config {}
}
