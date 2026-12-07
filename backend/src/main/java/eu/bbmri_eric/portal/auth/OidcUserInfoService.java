package eu.bbmri_eric.portal.auth;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import eu.bbmri_eric.portal.setting.SettingService;
import eu.bbmri_eric.portal.setting.SettingsUpdatedEvent;
import java.net.http.HttpClient;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Duration;
import java.util.HexFormat;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.event.TransactionalEventListener;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

@Service
class OidcUserInfoService {

  private static final Logger log = LoggerFactory.getLogger(OidcUserInfoService.class);
  private static final Duration CACHE_DURATION = Duration.ofMinutes(15);
  private static final long MAX_CACHE_SIZE = 10_000;
  private static final String DISCOVERY_PATH = "/.well-known/openid-configuration";
  private static final Duration TIMEOUT = Duration.ofSeconds(10);

  private final SettingService settings;
  private final RestClient restClient;
  private final Cache<String, OidcUserInfo> cache =
      Caffeine.newBuilder().expireAfterWrite(CACHE_DURATION).maximumSize(MAX_CACHE_SIZE).build();
  private volatile Optional<String> userInfoEndpoint;

  @Autowired
  OidcUserInfoService(SettingService settings) {
    this(settings, RestClient.builder().requestFactory(requestFactory()));
  }

  OidcUserInfoService(SettingService settings, RestClient.Builder restClientBuilder) {
    this.settings = settings;
    this.restClient = restClientBuilder.build();
  }

  @TransactionalEventListener(fallbackExecution = true)
  void onSettingsUpdated(SettingsUpdatedEvent event) {
    synchronized (this) {
      userInfoEndpoint = null;
      cache.invalidateAll();
    }
  }

  Optional<OidcUserInfo> fetchUserInfo(String accessToken) {
    Optional<String> endpoint = userInfoEndpoint();
    if (endpoint.isEmpty() || accessToken == null || accessToken.isBlank()) {
      return Optional.empty();
    }
    String key = hash(accessToken);
    OidcUserInfo cached = cache.getIfPresent(key);
    if (cached != null) {
      return Optional.of(cached);
    }
    Optional<OidcUserInfo> userInfo = fetchRemote(endpoint.get(), accessToken);
    userInfo.ifPresent(info -> cache.put(key, info));
    return userInfo;
  }

  private Optional<String> userInfoEndpoint() {
    Optional<String> endpoint = userInfoEndpoint;
    if (endpoint != null) {
      return endpoint;
    }
    synchronized (this) {
      if (userInfoEndpoint != null) {
        return userInfoEndpoint;
      }
      String discoveryUri = settings.get().oidcAuthority().replaceAll("/+$", "") + DISCOVERY_PATH;
      try {
        userInfoEndpoint = discoverUserInfoEndpoint(discoveryUri);
        return userInfoEndpoint;
      } catch (RestClientException e) {
        log.error(
            "Could not fetch the OIDC discovery document at {}: {}", discoveryUri, e.getMessage());
        return Optional.empty();
      }
    }
  }

  private Optional<String> discoverUserInfoEndpoint(String discoveryUri) {
    Discovery discovery = restClient.get().uri(discoveryUri).retrieve().body(Discovery.class);
    if (discovery == null || discovery.userInfoEndpoint() == null) {
      log.error("OIDC discovery document at {} has no userinfo_endpoint", discoveryUri);
      return Optional.empty();
    }
    log.info("OIDC userinfo endpoint configured: {}", discovery.userInfoEndpoint());
    return Optional.of(discovery.userInfoEndpoint());
  }

  private Optional<OidcUserInfo> fetchRemote(String endpoint, String accessToken) {
    try {
      return Optional.ofNullable(
          restClient
              .get()
              .uri(endpoint)
              .headers(headers -> headers.setBearerAuth(accessToken))
              .retrieve()
              .body(OidcUserInfo.class));
    } catch (RestClientException e) {
      log.warn("Could not fetch userinfo from {}: {}", endpoint, e.getMessage());
      return Optional.empty();
    }
  }

  private static JdkClientHttpRequestFactory requestFactory() {
    JdkClientHttpRequestFactory factory =
        new JdkClientHttpRequestFactory(HttpClient.newBuilder().connectTimeout(TIMEOUT).build());
    factory.setReadTimeout(TIMEOUT);
    return factory;
  }

  private static String hash(String token) {
    try {
      byte[] digest =
          MessageDigest.getInstance("SHA-256").digest(token.getBytes(StandardCharsets.UTF_8));
      return HexFormat.of().formatHex(digest);
    } catch (NoSuchAlgorithmException e) {
      throw new IllegalStateException("SHA-256 is not available", e);
    }
  }

  @JsonIgnoreProperties(ignoreUnknown = true)
  private record Discovery(@JsonProperty("userinfo_endpoint") String userInfoEndpoint) {}
}
