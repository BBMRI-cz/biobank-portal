package eu.bbmri_eric.portal.collection;

public record DirectoryCollection(
    String id, String biobankId, String parentId, boolean withdrawn, CollectionData data) {}
