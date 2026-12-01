package eu.bbmri_eric.portal.setting;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Pattern;
import java.net.URI;
import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;
import org.springframework.validation.annotation.Validated;

@Validated
@ConfigurationProperties("portal")
public record SettingProperties(
    @Valid @DefaultValue Biobank biobank,
    @Valid @DefaultValue Directory directory,
    @Valid @DefaultValue Oidc oidc) {

  public record Biobank(
      String name,
      @Pattern(regexp = Settings.DIRECTORY_ID_PATTERN, message = Settings.DIRECTORY_ID_MESSAGE)
          String directoryId) {}

  public record Directory(
      @DefaultValue("https://directory.bbmri-eric.eu/ERIC/directory/graphql") @HttpUrl URI url,
      @DefaultValue("true") boolean verifyBiobank,
      @DefaultValue("10s") Duration timeout) {}

  public record Oidc(
      @HttpUrl String authority,
      String clientId,
      @DefaultValue("openid profile email") String scope) {}
}
