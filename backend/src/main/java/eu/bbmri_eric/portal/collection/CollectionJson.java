package eu.bbmri_eric.portal.collection;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import org.springframework.stereotype.Component;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.ObjectMapper;

@Component
class CollectionJson {

  private static final TypeReference<Map<String, Object>> OBJECT_MAP = new TypeReference<>() {};
  private static final TypeReference<Map<String, FieldChange>> CHANGE_MAP =
      new TypeReference<>() {};

  private final ObjectMapper objectMapper;

  CollectionJson(ObjectMapper objectMapper) {
    this.objectMapper = objectMapper;
  }

  String write(CollectionData data) {
    return objectMapper.writeValueAsString(data);
  }

  CollectionData read(String json) {
    return json == null ? null : objectMapper.readValue(json, CollectionData.class);
  }

  Map<String, FieldChange> diff(CollectionData before, CollectionData after) {
    Map<String, Object> from = objectMapper.convertValue(before, OBJECT_MAP);
    Map<String, Object> to = objectMapper.convertValue(after, OBJECT_MAP);
    Map<String, FieldChange> changes = new LinkedHashMap<>();
    from.forEach(
        (field, value) -> {
          if (!Objects.equals(value, to.get(field))) {
            changes.put(field, new FieldChange(value, to.get(field)));
          }
        });
    return changes;
  }

  String writeChanges(Map<String, FieldChange> changes) {
    return objectMapper.writeValueAsString(changes);
  }

  Map<String, FieldChange> readChanges(String json) {
    return objectMapper.readValue(json, CHANGE_MAP);
  }
}
