package eu.bbmri_eric.portal.collection;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.time.Instant;
import java.util.Objects;

@Entity
@Table(name = "collection")
class CollectionRecord {

  @Id private String id;

  @Column(name = "biobank_id", nullable = false)
  private String biobankId;

  @Column(name = "parent_id")
  private String parentId;

  @Column(nullable = false)
  private boolean withdrawn;

  @Column(name = "in_directory", nullable = false)
  private boolean inDirectory;

  @Column(name = "directory_data")
  private String directoryData;

  @Column(name = "local_data")
  private String localData;

  @Column(name = "local_base_data")
  private String localBaseData;

  @Column(name = "edited_by")
  private String editedBy;

  @Column(name = "edited_at")
  private Instant editedAt;

  @Column(name = "imported_at")
  private Instant importedAt;

  @Column(name = "created_locally", nullable = false)
  private boolean createdLocally;

  @Column(name = "withdrawn_locally", nullable = false)
  private boolean withdrawnLocally;

  @Version private long version;

  protected CollectionRecord() {}

  CollectionRecord(String id, String biobankId) {
    this.id = Objects.requireNonNull(id);
    this.biobankId = Objects.requireNonNull(biobankId);
  }

  String getId() {
    return id;
  }

  String getBiobankId() {
    return biobankId;
  }

  String getParentId() {
    return parentId;
  }

  boolean isWithdrawn() {
    return withdrawn;
  }

  boolean isInDirectory() {
    return inDirectory;
  }

  String getDirectoryData() {
    return directoryData;
  }

  String getLocalData() {
    return localData;
  }

  String getLocalBaseData() {
    return localBaseData;
  }

  String getEditedBy() {
    return editedBy;
  }

  Instant getEditedAt() {
    return editedAt;
  }

  Instant getImportedAt() {
    return importedAt;
  }

  long getVersion() {
    return version;
  }

  boolean isCreatedLocally() {
    return createdLocally;
  }

  boolean isWithdrawnLocally() {
    return withdrawnLocally;
  }

  boolean isEffectivelyWithdrawn() {
    return withdrawn || withdrawnLocally;
  }

  boolean isEdited() {
    return localData != null;
  }

  static CollectionRecord created(
      String id, String biobankId, String localData, String editedBy, Instant at) {
    CollectionRecord record = new CollectionRecord(id, biobankId);
    record.createdLocally = true;
    record.edit(localData, editedBy, at);
    return record;
  }

  void imported(String parentId, boolean withdrawn, String directoryData, Instant at) {
    this.parentId = parentId;
    this.withdrawn = withdrawn;
    this.directoryData = Objects.requireNonNull(directoryData);
    this.inDirectory = true;
    this.importedAt = at;
    if (createdLocally) {
      this.createdLocally = false;
      this.localBaseData = directoryData;
    }
  }

  void withdrawLocally() {
    this.withdrawnLocally = true;
  }

  void restoreLocally() {
    this.withdrawnLocally = false;
  }

  void missingFromDirectory() {
    this.inDirectory = false;
  }

  void edit(String localData, String editedBy, Instant at) {
    this.localData = Objects.requireNonNull(localData);
    this.localBaseData = directoryData;
    this.editedBy = editedBy;
    this.editedAt = at;
  }

  void discardEdit() {
    this.localData = null;
    this.localBaseData = null;
    this.editedBy = null;
    this.editedAt = null;
  }
}
