package eu.bbmri_eric.portal.collection;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

interface CollectionRepository extends JpaRepository<CollectionRecord, String> {

  List<CollectionRecord> findByBiobankIdOrderById(String biobankId);

  Optional<CollectionRecord> findByIdAndBiobankId(String id, String biobankId);
}
