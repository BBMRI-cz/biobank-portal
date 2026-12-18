package eu.bbmri_eric.portal.collection;

import java.util.List;
import org.springframework.data.repository.CrudRepository;

interface CollectionChangeRepository extends CrudRepository<CollectionChange, Long> {

  List<CollectionChange> findByCollectionIdOrderByChangedAtDesc(String collectionId);
}
