package eu.bbmri_eric.portal.collection;

public class StaleCollectionException extends RuntimeException {

  StaleCollectionException(String id) {
    super("Collection " + id + " was changed by someone else. Reload it and try again.");
  }
}
