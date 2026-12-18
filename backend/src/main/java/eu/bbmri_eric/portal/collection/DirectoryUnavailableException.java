package eu.bbmri_eric.portal.collection;

public class DirectoryUnavailableException extends RuntimeException {

  DirectoryUnavailableException(String message, Throwable cause) {
    super(message, cause);
  }
}
