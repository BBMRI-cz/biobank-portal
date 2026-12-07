package eu.bbmri_eric.portal.user;

import java.util.EnumSet;
import java.util.Optional;
import java.util.Set;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class UserService {

  private final UserRepository repository;
  private final Set<String> adminSubjects;

  UserService(UserRepository repository, AuthProperties properties) {
    this.repository = repository;
    this.adminSubjects = Set.copyOf(properties.adminSubjects());
  }

  @Transactional
  public CurrentUser signIn(String subjectId, String username) {
    User user =
        repository.findBySubjectId(subjectId).orElseGet(() -> new User(subjectId, username));
    user.rename(username);
    user.assignRoles(rolesFor(subjectId));
    return CurrentUser.from(repository.save(user));
  }

  @Transactional(readOnly = true)
  public Optional<CurrentUser> find(String subjectId) {
    return repository.findBySubjectId(subjectId).map(CurrentUser::from);
  }

  private Set<UserRole> rolesFor(String subjectId) {
    return adminSubjects.contains(subjectId)
        ? EnumSet.of(UserRole.BIOBANKER, UserRole.ADMIN)
        : EnumSet.of(UserRole.BIOBANKER);
  }
}
