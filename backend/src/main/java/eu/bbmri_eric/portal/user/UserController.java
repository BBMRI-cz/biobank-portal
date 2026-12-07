package eu.bbmri_eric.portal.user;

import java.util.Set;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/userinfo")
class UserController {

  private final UserService service;

  UserController(UserService service) {
    this.service = service;
  }

  @GetMapping
  ResponseEntity<UserInfo> userInfo(Authentication authentication) {
    return ResponseEntity.of(
        service
            .find(authentication.getName())
            .map(user -> new UserInfo(user.username(), user.roles())));
  }

  record UserInfo(String username, Set<UserRole> roles) {}
}
