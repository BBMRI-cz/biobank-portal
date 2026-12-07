package eu.bbmri_eric.portal.user;

import java.util.Set;

public record CurrentUser(String subjectId, String username, Set<UserRole> roles) {

  static CurrentUser from(User user) {
    return new CurrentUser(user.getSubjectId(), user.getUsername(), user.getRoles());
  }
}
