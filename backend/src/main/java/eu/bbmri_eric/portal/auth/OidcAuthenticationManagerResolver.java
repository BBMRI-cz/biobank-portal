package eu.bbmri_eric.portal.auth;

import com.nimbusds.jose.JOSEObjectType;
import com.nimbusds.jose.proc.DefaultJOSEObjectTypeVerifier;
import eu.bbmri_eric.portal.setting.SettingService;
import eu.bbmri_eric.portal.setting.SettingsUpdatedEvent;
import eu.bbmri_eric.portal.user.UserService;
import jakarta.servlet.http.HttpServletRequest;
import java.time.Duration;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.AuthenticationManagerResolver;
import org.springframework.security.authentication.AuthenticationServiceException;
import org.springframework.security.authentication.ProviderManager;
import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator;
import org.springframework.security.oauth2.jwt.JwtIssuerValidator;
import org.springframework.security.oauth2.jwt.JwtTimestampValidator;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationProvider;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionalEventListener;

@Component
class OidcAuthenticationManagerResolver
    implements AuthenticationManagerResolver<HttpServletRequest> {

  private static final Logger log =
      LoggerFactory.getLogger(OidcAuthenticationManagerResolver.class);
  private static final Duration CLOCK_SKEW = Duration.ofSeconds(10);

  private final SettingService settings;
  private final OidcJwtAuthenticationConverter converter;
  private volatile AuthenticationManager manager;

  OidcAuthenticationManagerResolver(
      SettingService settings, UserService users, OidcUserInfoService userInfo) {
    this.settings = settings;
    this.converter = new OidcJwtAuthenticationConverter(users, userInfo);
  }

  @TransactionalEventListener(fallbackExecution = true)
  void onSettingsUpdated(SettingsUpdatedEvent event) {
    synchronized (this) {
      manager = null;
      log.info("OIDC settings changed, authentication will be initialised on the next request");
    }
  }

  @Override
  public AuthenticationManager resolve(HttpServletRequest request) {
    AuthenticationManager current = manager;
    return current != null ? current : initialize();
  }

  private synchronized AuthenticationManager initialize() {
    if (manager != null) {
      return manager;
    }
    String issuer = settings.get().oidcAuthority();
    try {
      NimbusJwtDecoder decoder =
          NimbusJwtDecoder.withIssuerLocation(issuer)
              .jwtProcessorCustomizer(
                  processor ->
                      processor.setJWSTypeVerifier(
                          new DefaultJOSEObjectTypeVerifier<>(
                              new JOSEObjectType("at+jwt"), JOSEObjectType.JWT, null)))
              .build();
      decoder.setJwtValidator(
          new DelegatingOAuth2TokenValidator<>(
              new JwtTimestampValidator(CLOCK_SKEW), new JwtIssuerValidator(issuer)));
      JwtAuthenticationProvider provider = new JwtAuthenticationProvider(decoder);
      provider.setJwtAuthenticationConverter(converter);
      manager = new ProviderManager(provider);
      log.info("OIDC authentication initialised for issuer {}", issuer);
      return manager;
    } catch (RuntimeException e) {
      log.error(
          "Could not initialise OIDC authentication for issuer {}: {}", issuer, e.getMessage());
      throw new AuthenticationServiceException("The OIDC provider is not available", e);
    }
  }
}
