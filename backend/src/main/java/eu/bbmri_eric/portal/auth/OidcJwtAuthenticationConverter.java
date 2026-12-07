package eu.bbmri_eric.portal.auth;

import eu.bbmri_eric.portal.user.CurrentUser;
import eu.bbmri_eric.portal.user.UserService;
import java.util.Set;
import java.util.stream.Collectors;
import org.jspecify.annotations.NonNull;
import org.springframework.core.convert.converter.Converter;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.InvalidBearerTokenException;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;

class OidcJwtAuthenticationConverter implements Converter<Jwt, JwtAuthenticationToken> {

  private final UserService users;
  private final OidcUserInfoService userInfo;

  OidcJwtAuthenticationConverter(UserService users, OidcUserInfoService userInfo) {
    this.users = users;
    this.userInfo = userInfo;
  }

  @Override
  public JwtAuthenticationToken convert(@NonNull Jwt jwt) {
    String subjectId = jwt.getSubject();
    if (subjectId == null || subjectId.isBlank()) {
      throw new InvalidBearerTokenException("The access token has no 'sub' claim");
    }
    String username =
        userInfo
            .fetchUserInfo(jwt.getTokenValue())
            .map(OidcUserInfo::fullName)
            .filter(name -> !name.isBlank())
            .orElse(subjectId);
    CurrentUser user = signIn(subjectId, username);
    return new JwtAuthenticationToken(jwt, authorities(user), subjectId);
  }

  private CurrentUser signIn(String subjectId, String username) {
    try {
      return users.signIn(subjectId, username);
    } catch (DataIntegrityViolationException e) {
      return users.signIn(subjectId, username);
    }
  }

  private static Set<GrantedAuthority> authorities(CurrentUser user) {
    return user.roles().stream()
        .map(role -> new SimpleGrantedAuthority(role.authority()))
        .collect(Collectors.toUnmodifiableSet());
  }
}
