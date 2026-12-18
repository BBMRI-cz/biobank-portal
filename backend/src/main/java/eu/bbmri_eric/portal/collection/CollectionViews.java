package eu.bbmri_eric.portal.collection;

import java.time.Instant;
import java.util.List;
import java.util.Map;

public final class CollectionViews {

  private CollectionViews() {}

  public record Summary(
      String id,
      String name,
      String acronym,
      String orderOfMagnitude,
      List<String> materials,
      boolean withdrawn,
      CollectionStatus status,
      String editedBy,
      Instant editedAt) {}

  public record Listing(
      String biobankId, List<Summary> collections, CollectionImporter.ImportResult lastImport) {}

  public record Detail(
      String id,
      String biobankId,
      String parentId,
      boolean withdrawn,
      boolean withdrawnInDirectory,
      boolean withdrawnLocally,
      CollectionStatus status,
      long version,
      CollectionData directory,
      CollectionData local,
      CollectionData localBase,
      String editedBy,
      Instant editedAt,
      Instant importedAt,
      List<HistoryEntry> history) {}

  public record HistoryEntry(
      String action, String changedBy, Instant changedAt, Map<String, FieldChange> changes) {}
}
