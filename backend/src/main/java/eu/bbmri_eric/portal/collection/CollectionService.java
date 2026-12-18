package eu.bbmri_eric.portal.collection;

import eu.bbmri_eric.portal.collection.CollectionViews.Detail;
import eu.bbmri_eric.portal.collection.CollectionViews.HistoryEntry;
import eu.bbmri_eric.portal.collection.CollectionViews.Summary;
import eu.bbmri_eric.portal.setting.SettingService;
import java.time.Clock;
import java.time.Instant;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CollectionService {

  private static final CollectionData EMPTY =
      new CollectionData(
          null, null, null, null, null, null, null, null, null, null, null, null, null, null, null,
          null, null);

  private final CollectionRepository collections;
  private final CollectionChangeRepository changes;
  private final CollectionJson json;
  private final SettingService settings;
  private final ApplicationEventPublisher events;
  private final Clock clock;

  @Autowired
  CollectionService(
      CollectionRepository collections,
      CollectionChangeRepository changes,
      CollectionJson json,
      SettingService settings,
      ApplicationEventPublisher events) {
    this(collections, changes, json, settings, events, Clock.systemUTC());
  }

  CollectionService(
      CollectionRepository collections,
      CollectionChangeRepository changes,
      CollectionJson json,
      SettingService settings,
      ApplicationEventPublisher events,
      Clock clock) {
    this.collections = collections;
    this.changes = changes;
    this.json = json;
    this.settings = settings;
    this.events = events;
    this.clock = clock;
  }

  @Transactional(readOnly = true)
  public List<Summary> list() {
    return collections.findByBiobankIdOrderById(biobankId()).stream().map(this::summary).toList();
  }

  @Transactional(readOnly = true)
  public Detail get(String id) {
    return detail(find(id));
  }

  @Transactional(readOnly = true)
  public List<ExportedCollection> exportable() {
    return collections.findByBiobankIdOrderById(biobankId()).stream()
        .filter(
            record ->
                (record.isInDirectory() || record.isCreatedLocally())
                    && !record.isEffectivelyWithdrawn())
        .map(
            record ->
                new ExportedCollection(record.getId(), record.getBiobankId(), effective(record)))
        .toList();
  }

  @Transactional
  public Detail create(
      CollectionCreate create, CodeLists codeLists, String subject, String userName) {
    String biobankId = biobankId();
    Map<String, String> idErrors = new LinkedHashMap<>();
    String idError = CollectionValidator.idSuffixError(create.idSuffix());
    String id = biobankId + ":collection:" + (create.idSuffix() == null ? "" : create.idSuffix());
    if (idError != null) {
      idErrors.put("idSuffix", idError);
    } else if (collections.existsById(id)) {
      idErrors.put("idSuffix", "is already used by another collection");
    }
    CollectionData data = CollectionValidator.validate(create.fields(), codeLists, idErrors);
    Instant now = Instant.now(clock);
    CollectionRecord record =
        CollectionRecord.created(id, biobankId, json.write(data), userName, now);
    audit(record, CollectionChange.Action.CREATE, EMPTY, data, subject, userName, now);
    return saved(record);
  }

  @Transactional
  public Detail update(
      String id, CollectionUpdate update, CodeLists codeLists, String subject, String userName) {
    CollectionRecord record = find(id);
    checkVersion(record, update.version());
    CollectionData edited = CollectionValidator.validate(update, codeLists);
    CollectionData before = effective(record);
    CollectionData directory = json.read(record.getDirectoryData());
    Instant now = Instant.now(clock);
    if (edited.equals(directory)) {
      record.discardEdit();
    } else {
      record.edit(json.write(edited), userName, now);
    }
    audit(record, CollectionChange.Action.EDIT, before, edited, subject, userName, now);
    return saved(record);
  }

  @Transactional
  public Detail discardEdit(String id, Long version, String subject, String userName) {
    CollectionRecord record = find(id);
    checkVersion(record, version);
    if (record.isCreatedLocally()) {
      throw new CollectionActionException(
          "This collection was created in the portal, so there are no Directory values to go back"
              + " to.");
    }
    if (!record.isEdited()) {
      return detail(record);
    }
    CollectionData before = effective(record);
    record.discardEdit();
    audit(
        record,
        CollectionChange.Action.DISCARD,
        before,
        effective(record),
        subject,
        userName,
        Instant.now(clock));
    return saved(record);
  }

  @Transactional
  public Detail withdraw(String id, Long version, String subject, String userName) {
    CollectionRecord record = find(id);
    checkVersion(record, version);
    if (record.isEffectivelyWithdrawn()) {
      throw new CollectionActionException("This collection is already withdrawn.");
    }
    record.withdrawLocally();
    auditWithdrawal(record, CollectionChange.Action.WITHDRAW, false, true, subject, userName);
    return saved(record);
  }

  @Transactional
  public Detail restore(String id, Long version, String subject, String userName) {
    CollectionRecord record = find(id);
    checkVersion(record, version);
    if (record.isWithdrawn()) {
      throw new CollectionActionException(
          "This collection is withdrawn in the Directory and can only be restored there.");
    }
    if (!record.isWithdrawnLocally()) {
      throw new CollectionActionException("This collection is not withdrawn.");
    }
    record.restoreLocally();
    auditWithdrawal(record, CollectionChange.Action.RESTORE, true, false, subject, userName);
    return saved(record);
  }

  @Transactional
  public void applyImport(String biobankId, List<DirectoryCollection> imported) {
    Instant now = Instant.now(clock);
    Map<String, CollectionRecord> existing =
        collections.findByBiobankIdOrderById(biobankId).stream()
            .collect(Collectors.toMap(CollectionRecord::getId, Function.identity()));
    Map<String, CollectionRecord> seen = new HashMap<>();
    for (DirectoryCollection collection : imported) {
      if (!biobankId.equals(collection.biobankId())) {
        continue;
      }
      CollectionRecord record = existing.get(collection.id());
      if (record == null) {
        record = new CollectionRecord(collection.id(), biobankId);
      }
      record.imported(
          collection.parentId(), collection.withdrawn(), json.write(collection.data()), now);
      if (record.isEdited() && collection.data().equals(json.read(record.getLocalData()))) {
        record.discardEdit();
      }
      seen.put(record.getId(), collections.save(record));
    }
    existing.values().stream()
        .filter(record -> !seen.containsKey(record.getId()))
        .forEach(CollectionRecord::missingFromDirectory);
    events.publishEvent(new CollectionsChangedEvent(biobankId));
  }

  private Detail saved(CollectionRecord record) {
    CollectionRecord saved = collections.saveAndFlush(record);
    events.publishEvent(new CollectionsChangedEvent(saved.getBiobankId()));
    return detail(saved);
  }

  private void audit(
      CollectionRecord record,
      CollectionChange.Action action,
      CollectionData before,
      CollectionData after,
      String subject,
      String userName,
      Instant at) {
    Map<String, FieldChange> diff = json.diff(before, after);
    if (!diff.isEmpty()) {
      changes.save(
          new CollectionChange(
              record.getId(), action, subject, userName, at, json.writeChanges(diff)));
    }
  }

  private void auditWithdrawal(
      CollectionRecord record,
      CollectionChange.Action action,
      boolean before,
      boolean after,
      String subject,
      String userName) {
    changes.save(
        new CollectionChange(
            record.getId(),
            action,
            subject,
            userName,
            Instant.now(clock),
            json.writeChanges(Map.of("withdrawn", new FieldChange(before, after)))));
  }

  private CollectionRecord find(String id) {
    return collections
        .findByIdAndBiobankId(id, biobankId())
        .orElseThrow(() -> new CollectionNotFoundException(id));
  }

  private static void checkVersion(CollectionRecord record, Long version) {
    if (version == null || record.getVersion() != version) {
      throw new StaleCollectionException(record.getId());
    }
  }

  String biobankId() {
    return settings.get().biobankDirectoryId();
  }

  private CollectionData effective(CollectionRecord record) {
    return json.read(record.isEdited() ? record.getLocalData() : record.getDirectoryData());
  }

  private CollectionStatus status(CollectionRecord record) {
    if (record.isCreatedLocally()) {
      return CollectionStatus.NEW;
    }
    if (!record.isInDirectory()) {
      return CollectionStatus.REMOVED;
    }
    if (!record.isEdited()) {
      return CollectionStatus.SYNCED;
    }
    return Objects.equals(
            json.read(record.getLocalBaseData()), json.read(record.getDirectoryData()))
        ? CollectionStatus.EDITED
        : CollectionStatus.CONFLICT;
  }

  private Summary summary(CollectionRecord record) {
    CollectionData data = effective(record);
    return new Summary(
        record.getId(),
        data.name(),
        data.acronym(),
        data.orderOfMagnitude(),
        data.materials(),
        record.isEffectivelyWithdrawn(),
        status(record),
        record.getEditedBy(),
        record.getEditedAt());
  }

  private Detail detail(CollectionRecord record) {
    List<HistoryEntry> history =
        changes.findByCollectionIdOrderByChangedAtDesc(record.getId()).stream()
            .map(
                change ->
                    new HistoryEntry(
                        change.getAction().name(),
                        change.getChangedByName(),
                        change.getChangedAt(),
                        json.readChanges(change.getChanges())))
            .toList();
    return new Detail(
        record.getId(),
        record.getBiobankId(),
        record.getParentId(),
        record.isEffectivelyWithdrawn(),
        record.isWithdrawn(),
        record.isWithdrawnLocally(),
        status(record),
        record.getVersion(),
        json.read(record.getDirectoryData()),
        json.read(record.getLocalData()),
        json.read(record.getLocalBaseData()),
        record.getEditedBy(),
        record.getEditedAt(),
        record.getImportedAt(),
        history);
  }
}
