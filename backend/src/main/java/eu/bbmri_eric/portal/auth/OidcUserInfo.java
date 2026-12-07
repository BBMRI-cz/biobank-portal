package eu.bbmri_eric.portal.auth;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

@JsonIgnoreProperties(ignoreUnknown = true)
record OidcUserInfo(
    @JsonProperty("sub") String subject,
    @JsonProperty("preferred_username") String preferredUsername,
    @JsonProperty("name") String name,
    @JsonProperty("email") String email,
    @JsonProperty("given_name") String givenName,
    @JsonProperty("family_name") String familyName) {

  String fullName() {
    if (hasText(givenName) && hasText(familyName)) {
      return givenName + " " + familyName;
    }
    if (hasText(name)) {
      return name;
    }
    return subject;
  }

  private static boolean hasText(String value) {
    return value != null && !value.isBlank();
  }
}
