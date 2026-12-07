package eu.bbmri_eric.portal.user;

import static org.assertj.core.api.Assertions.assertThat;

import eu.bbmri_eric.portal.TestcontainersConfiguration;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.context.annotation.Import;

@DataJpaTest
@Import(TestcontainersConfiguration.class)
class UserServiceIT {

  private static final String ADMIN = "admin-sub@lifescience-ri.eu";
  private static final String BIOBANKER = "biobanker-sub@lifescience-ri.eu";

  @Autowired UserRepository repository;

  @BeforeEach
  void clear() {
    repository.deleteAll();
  }

  private UserService service(List<String> adminSubjects) {
    return new UserService(repository, new AuthProperties(adminSubjects));
  }

  @Test
  void createsABiobankerOnFirstSignIn() {
    CurrentUser user = service(List.of(ADMIN)).signIn(BIOBANKER, "Jana Nováková");

    assertThat(user)
        .isEqualTo(new CurrentUser(BIOBANKER, "Jana Nováková", Set.of(UserRole.BIOBANKER)));
    assertThat(repository.findBySubjectId(BIOBANKER)).isPresent();
  }

  @Test
  void grantsAdminToConfiguredSubjects() {
    CurrentUser user = service(List.of(ADMIN)).signIn(ADMIN, "Petr Svoboda");

    assertThat(user.roles()).containsExactlyInAnyOrder(UserRole.BIOBANKER, UserRole.ADMIN);
  }

  @Test
  void dropsAdminWhenTheSubjectIsRemovedFromConfiguration() {
    service(List.of(ADMIN)).signIn(ADMIN, "Petr Svoboda");

    CurrentUser user = service(List.of()).signIn(ADMIN, "Petr Svoboda");

    assertThat(user.roles()).containsExactly(UserRole.BIOBANKER);
    assertThat(service(List.of()).find(ADMIN).orElseThrow().roles())
        .containsExactly(UserRole.BIOBANKER);
  }

  @Test
  void keepsOneAccountAndUpdatesTheName() {
    UserService service = service(List.of());
    service.signIn(BIOBANKER, "Jana Nováková");

    service.signIn(BIOBANKER, "Jana Dvořáková");

    assertThat(repository.count()).isEqualTo(1);
    assertThat(service.find(BIOBANKER).orElseThrow().username()).isEqualTo("Jana Dvořáková");
  }

  @Test
  void findsNothingForUnknownSubjects() {
    assertThat(service(List.of()).find("unknown")).isEmpty();
  }
}
