package eu.bbmri_eric.portal.collection;

public class CollectionNotFoundException extends RuntimeException {

  CollectionNotFoundException(String id) {
    super("Collection " + id + " does not exist in this biobank.");
  }
}
