package eu.bbmri_eric.portal.user;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.Table;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.Objects;
import java.util.Set;

@Entity
@Table(name = "user_account")
class User {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @Column(name = "subject_id", nullable = false, unique = true)
  private String subjectId;

  @Column(nullable = false)
  private String username;

  @ElementCollection(fetch = FetchType.EAGER)
  @CollectionTable(name = "user_roles", joinColumns = @JoinColumn(name = "user_id"))
  @Column(name = "role")
  @Enumerated(EnumType.STRING)
  private Set<UserRole> roles = new HashSet<>();

  protected User() {}

  User(String subjectId, String username) {
    this.subjectId = Objects.requireNonNull(subjectId);
    this.username = Objects.requireNonNull(username);
  }

  Long getId() {
    return id;
  }

  String getSubjectId() {
    return subjectId;
  }

  String getUsername() {
    return username;
  }

  Set<UserRole> getRoles() {
    return roles.isEmpty() ? EnumSet.noneOf(UserRole.class) : EnumSet.copyOf(roles);
  }

  void rename(String newUsername) {
    if (!username.equals(newUsername)) {
      username = Objects.requireNonNull(newUsername);
    }
  }

  void assignRoles(Set<UserRole> newRoles) {
    if (!roles.equals(newRoles)) {
      roles.clear();
      roles.addAll(newRoles);
    }
  }
}
