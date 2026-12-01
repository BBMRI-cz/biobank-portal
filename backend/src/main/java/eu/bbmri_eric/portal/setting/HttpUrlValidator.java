package eu.bbmri_eric.portal.setting;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import java.net.URI;
import java.net.URISyntaxException;
import java.util.Optional;

final class HttpUrlValidator {

  private HttpUrlValidator() {}

  static Optional<URI> parse(String value) {
    if (value == null) {
      return Optional.empty();
    }
    try {
      return Optional.of(new URI(value)).filter(HttpUrlValidator::isHttpUrl);
    } catch (URISyntaxException e) {
      return Optional.empty();
    }
  }

  static boolean isHttpUrl(URI uri) {
    String scheme = uri.getScheme();
    return ("http".equalsIgnoreCase(scheme) || "https".equalsIgnoreCase(scheme))
        && uri.getHost() != null;
  }

  static final class ForString implements ConstraintValidator<HttpUrl, String> {
    @Override
    public boolean isValid(String value, ConstraintValidatorContext context) {
      return value == null || parse(value).isPresent();
    }
  }

  static final class ForUri implements ConstraintValidator<HttpUrl, URI> {
    @Override
    public boolean isValid(URI value, ConstraintValidatorContext context) {
      return value == null || isHttpUrl(value);
    }
  }
}
