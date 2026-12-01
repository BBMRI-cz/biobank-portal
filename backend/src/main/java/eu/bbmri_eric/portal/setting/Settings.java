package eu.bbmri_eric.portal.setting;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import java.net.URI;
import java.time.Duration;
import java.util.Optional;

public record Settings(
    @NotBlank String biobankName,
    @NotBlank @Pattern(regexp = DIRECTORY_ID_PATTERN, message = DIRECTORY_ID_MESSAGE)
        String biobankDirectoryId,
    @NotBlank @HttpUrl String directoryUrl,
    @NotNull @Min(1) @Max(300) Integer directoryTimeoutSeconds,
    @NotNull Boolean directoryVerifyBiobank,
    @NotBlank @HttpUrl String oidcAuthority,
    @NotBlank String oidcClientId,
    @NotBlank String oidcScope) {

  public static final String DIRECTORY_ID_PATTERN = "^bbmri-eric:ID:CZ_[A-Za-z0-9_]+$";
  public static final String DIRECTORY_ID_MESSAGE =
      "must look like bbmri-eric:ID:CZ_<local id>, e.g. bbmri-eric:ID:CZ_MMCI";

  static Settings defaults(SettingProperties properties) {
    SettingProperties.Biobank biobank = properties.biobank();
    SettingProperties.Directory directory = properties.directory();
    SettingProperties.Oidc oidc = properties.oidc();
    return new Settings(
        biobank.name(),
        biobank.directoryId(),
        directory.url().toString(),
        Math.toIntExact(directory.timeout().toSeconds()),
        directory.verifyBiobank(),
        oidc.authority(),
        oidc.clientId(),
        oidc.scope());
  }

  public Optional<URI> directoryUri() {
    return HttpUrlValidator.parse(directoryUrl);
  }

  public Duration directoryTimeout() {
    return Duration.ofSeconds(directoryTimeoutSeconds);
  }
}
