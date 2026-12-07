package eu.bbmri_eric.portal.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import eu.bbmri_eric.portal.user.CurrentUser;
import eu.bbmri_eric.portal.user.UserRole;
import eu.bbmri_eric.portal.user.UserService;
import java.time.Instant;
import java.util.EnumSet;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.InvalidBearerTokenException;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;

class OidcJwtAuthenticationConverterTest {

  private static final String SUBJECT = "jana-sub@lifescience-ri.eu";
  private static final String TOKEN = "access-token";

  private final UserService users = mock(UserService.class);
  private final OidcUserInfoService userInfo = mock(OidcUserInfoService.class);
  private final OidcJwtAuthenticationConverter converter =
      new OidcJwtAuthenticationConverter(users, userInfo);

  private static Jwt jwt(String subject) {
    Jwt.Builder builder =
        Jwt.withTokenValue(TOKEN)
            .header("alg", "RS256")
            .issuedAt(Instant.parse("2026-03-14T08:00:00Z"))
            .expiresAt(Instant.parse("2026-03-14T09:00:00Z"));
    if (subject != null) {
      builder.subject(subject);
    }
    return builder.claim("scope", "openid").build();
  }

  private static OidcUserInfo info(String givenName, String familyName, String name) {
    return new OidcUserInfo(SUBJECT, null, name, null, givenName, familyName);
  }

  @Test
  void signsInWithTheNameFromUserinfoAndMapsRolesToAuthorities() {
    when(userInfo.fetchUserInfo(TOKEN)).thenReturn(Optional.of(info("Jana", "Nováková", null)));
    when(users.signIn(SUBJECT, "Jana Nováková"))
        .thenReturn(
            new CurrentUser(
                SUBJECT, "Jana Nováková", EnumSet.of(UserRole.BIOBANKER, UserRole.ADMIN)));

    JwtAuthenticationToken authentication = converter.convert(jwt(SUBJECT));

    assertThat(authentication.getName()).isEqualTo(SUBJECT);
    assertThat(authentication.getAuthorities())
        .extracting(GrantedAuthority::getAuthority)
        .containsExactlyInAnyOrder("ROLE_BIOBANKER", "ROLE_ADMIN");
  }

  @Test
  void usesTheNameClaimWhenGivenAndFamilyNamesAreMissing() {
    when(userInfo.fetchUserInfo(TOKEN)).thenReturn(Optional.of(info(null, null, "J. Nováková")));
    when(users.signIn(SUBJECT, "J. Nováková"))
        .thenReturn(new CurrentUser(SUBJECT, "J. Nováková", EnumSet.of(UserRole.BIOBANKER)));

    assertThat(converter.convert(jwt(SUBJECT)).getName()).isEqualTo(SUBJECT);
  }

  @Test
  void fallsBackToTheSubjectWhenUserinfoIsUnavailable() {
    when(userInfo.fetchUserInfo(TOKEN)).thenReturn(Optional.empty());
    when(users.signIn(SUBJECT, SUBJECT))
        .thenReturn(new CurrentUser(SUBJECT, SUBJECT, EnumSet.of(UserRole.BIOBANKER)));

    assertThat(converter.convert(jwt(SUBJECT)).getAuthorities())
        .extracting(GrantedAuthority::getAuthority)
        .containsExactly("ROLE_BIOBANKER");
  }

  @Test
  void retriesWhenAConcurrentRequestCreatedTheUser() {
    when(userInfo.fetchUserInfo(TOKEN)).thenReturn(Optional.empty());
    when(users.signIn(SUBJECT, SUBJECT))
        .thenThrow(new DataIntegrityViolationException("duplicate subject"))
        .thenReturn(new CurrentUser(SUBJECT, SUBJECT, EnumSet.of(UserRole.BIOBANKER)));

    assertThat(converter.convert(jwt(SUBJECT)).getName()).isEqualTo(SUBJECT);
  }

  @Test
  void rejectsTokensWithoutSubject() {
    assertThatThrownBy(() -> converter.convert(jwt(null)))
        .isInstanceOf(InvalidBearerTokenException.class);

    verifyNoInteractions(users);
  }
}
