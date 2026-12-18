package eu.bbmri_eric.portal.collection;

import java.util.Map;

public class InvalidCollectionException extends RuntimeException {

  private final Map<String, String> errors;

  InvalidCollectionException(Map<String, String> errors) {
    super("The collection is invalid: " + errors);
    this.errors = Map.copyOf(errors);
  }

  public Map<String, String> errors() {
    return errors;
  }
}
