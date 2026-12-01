package eu.bbmri_eric.portal.setting;

import jakarta.annotation.PostConstruct;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.stream.StreamSupport;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.ObjectMapper;

@Service
public class SettingService {

  private static final Logger log = LoggerFactory.getLogger(SettingService.class);

  private static final TypeReference<Map<String, String>> SETTING_MAP = new TypeReference<>() {};

  private static final Map<String, String> ENV_VARS =
      Map.of(
          "biobankName", "PORTAL_BIOBANK_NAME",
          "biobankDirectoryId", "PORTAL_BIOBANK_DIRECTORY_ID",
          "oidcAuthority", "PORTAL_OIDC_AUTHORITY",
          "oidcClientId", "PORTAL_OIDC_CLIENT_ID");

  private final SettingRepository repository;
  private final SettingProperties properties;
  private final ObjectMapper objectMapper;
  private final ApplicationEventPublisher events;

  SettingService(
      SettingRepository repository,
      SettingProperties properties,
      ObjectMapper objectMapper,
      ApplicationEventPublisher events) {
    this.repository = repository;
    this.properties = properties;
    this.objectMapper = objectMapper;
    this.events = events;
  }

  @PostConstruct
  void seed() {
    Map<String, String> stored = load();
    Map<String, String> defaults = toMap(Settings.defaults(properties));
    List<String> missing =
        ENV_VARS.keySet().stream()
            .filter(name -> !stored.containsKey(name) && isBlank(defaults.get(name)))
            .sorted()
            .map(name -> name + " (" + ENV_VARS.get(name) + ")")
            .toList();
    if (!missing.isEmpty()) {
      throw new IllegalStateException(
          "Settings missing in the database and in the configuration: "
              + String.join(", ", missing));
    }
    defaults.forEach(
        (name, value) -> {
          if (!stored.containsKey(name) && !isBlank(value)) {
            repository.save(new Setting(name, value));
            log.info("Setting {} initialised from configuration", name);
          }
        });
  }

  @Transactional(readOnly = true)
  public Settings get() {
    return objectMapper.convertValue(load(), Settings.class);
  }

  @Transactional
  public Settings update(Settings settings) {
    toMap(settings)
        .forEach(
            (name, value) ->
                repository
                    .findById(name)
                    .ifPresentOrElse(
                        setting -> setting.setValue(value),
                        () -> repository.save(new Setting(name, value))));
    Settings updated = get();
    events.publishEvent(new SettingsUpdatedEvent(updated));
    return updated;
  }

  private Map<String, String> load() {
    return StreamSupport.stream(repository.findAll().spliterator(), false)
        .collect(Collectors.toMap(Setting::getName, Setting::getValue));
  }

  private static boolean isBlank(String value) {
    return value == null || value.isBlank();
  }

  private Map<String, String> toMap(Settings settings) {
    return objectMapper.convertValue(settings, SETTING_MAP);
  }
}
