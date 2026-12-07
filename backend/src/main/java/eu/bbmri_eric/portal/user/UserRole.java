package eu.bbmri_eric.portal.user;

public enum UserRole {
  BIOBANKER,
  ADMIN;

  public String authority() {
    return "ROLE_" + name();
  }
}
