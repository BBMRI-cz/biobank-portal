package eu.bbmri_eric.portal.user;

import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import eu.bbmri_eric.portal.config.SecurityConfig;
import jakarta.servlet.http.HttpServletRequest;
import java.util.EnumSet;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.AuthenticationManagerResolver;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.json.JsonCompareMode;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(UserController.class)
@Import(SecurityConfig.class)
class UserControllerTest {

  private static final String SUBJECT = "jana-sub@lifescience-ri.eu";

  @Autowired MockMvc mvc;

  @MockitoBean AuthenticationManagerResolver<HttpServletRequest> authenticationManagerResolver;
  @MockitoBean UserService service;

  @Test
  void returnsTheSignedInUserWithRoles() throws Exception {
    when(service.find(SUBJECT))
        .thenReturn(
            Optional.of(
                new CurrentUser(
                    SUBJECT, "Jana Nováková", EnumSet.of(UserRole.BIOBANKER, UserRole.ADMIN))));

    mvc.perform(get("/api/userinfo").with(jwt().jwt(token -> token.subject(SUBJECT))))
        .andExpect(status().isOk())
        .andExpect(
            content()
                .json(
                    """
                    {"username": "Jana Nováková", "roles": ["BIOBANKER", "ADMIN"]}
                    """,
                    JsonCompareMode.LENIENT));
  }

  @Test
  void returnsNotFoundWhenTheUserIsNotStored() throws Exception {
    when(service.find(SUBJECT)).thenReturn(Optional.empty());

    mvc.perform(get("/api/userinfo").with(jwt().jwt(token -> token.subject(SUBJECT))))
        .andExpect(status().isNotFound());
  }

  @Test
  void answersUnauthorizedWithAProblemDetailWithoutAToken() throws Exception {
    mvc.perform(get("/api/userinfo"))
        .andExpect(status().isUnauthorized())
        .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
        .andExpect(jsonPath("$.status").value(401))
        .andExpect(jsonPath("$.instance").value("/api/userinfo"));
  }
}
