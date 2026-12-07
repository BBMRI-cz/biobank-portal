package eu.bbmri_eric.portal.user;

import java.util.Optional;
import org.springframework.data.repository.CrudRepository;

interface UserRepository extends CrudRepository<User, Long> {

  Optional<User> findBySubjectId(String subjectId);
}
