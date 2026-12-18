package eu.bbmri_eric.portal.collection;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;

@Entity
@Table(name = "collection_change")
class CollectionChange {

  enum Action {
    CREATE,
    EDIT,
    DISCARD,
    WITHDRAW,
    RESTORE
  }

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @Column(name = "collection_id", nullable = false)
  private String collectionId;

  @Enumerated(EnumType.STRING)
  @Column(nullable = false)
  private Action action;

  @Column(name = "changed_by", nullable = false)
  private String changedBy;

  @Column(name = "changed_by_name", nullable = false)
  private String changedByName;

  @Column(name = "changed_at", nullable = false)
  private Instant changedAt;

  @Column(nullable = false)
  private String changes;

  protected CollectionChange() {}

  CollectionChange(
      String collectionId,
      Action action,
      String changedBy,
      String changedByName,
      Instant changedAt,
      String changes) {
    this.collectionId = collectionId;
    this.action = action;
    this.changedBy = changedBy;
    this.changedByName = changedByName;
    this.changedAt = changedAt;
    this.changes = changes;
  }

  String getCollectionId() {
    return collectionId;
  }

  Action getAction() {
    return action;
  }

  String getChangedBy() {
    return changedBy;
  }

  String getChangedByName() {
    return changedByName;
  }

  Instant getChangedAt() {
    return changedAt;
  }

  String getChanges() {
    return changes;
  }
}
