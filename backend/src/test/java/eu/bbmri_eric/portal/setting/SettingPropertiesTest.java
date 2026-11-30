package eu.bbmri_eric.portal.setting;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.boot.validation.autoconfigure.ValidationAutoConfiguration;
import org.springframework.context.annotation.Configuration;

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

  @Configuration(proxyBeanMethods = false)
  @EnableConfigurationProperties(SettingProperties.class)
  static class Config {}
}
