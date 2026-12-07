package eu.bbmri_eric.portal.biobank;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import eu.bbmri_eric.portal.config.SecurityConfig;
import jakarta.servlet.http.HttpServletRequest;
import java.time.Instant;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.authentication.AuthenticationManagerResolver;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.json.JsonCompareMode;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(DirectoryStatusController.class)
@Import(SecurityConfig.class)
class DirectoryStatusControllerTest {

  @Autowired MockMvc mvc;

  @MockitoBean AuthenticationManagerResolver<HttpServletRequest> authenticationManagerResolver;

  @MockitoBean BiobankDirectoryCheck directoryCheck;

  @Test
  void returnsTheDirectoryCheckWithoutLogin() throws Exception {
    when(directoryCheck.result())
        .thenReturn(
            new DirectoryCheckResult(DirectoryStatus.FOUND, Instant.parse("2026-03-14T08:15:00Z")));

    mvc.perform(get("/api/directory/status"))
        .andExpect(status().isOk())
        .andExpect(
            content()
                .json(
                    """
                    {"status": "FOUND", "checkedAt": "2026-03-14T08:15:00Z"}
                    """,
                    JsonCompareMode.STRICT));
  }

  @Test
  void returnsNullCheckTimeBeforeTheFirstCheck() throws Exception {
    when(directoryCheck.result())
        .thenReturn(new DirectoryCheckResult(DirectoryStatus.UNVERIFIED, null));

    mvc.perform(get("/api/directory/status"))
        .andExpect(status().isOk())
        .andExpect(
            content()
                .json(
                    """
                    {"status": "UNVERIFIED", "checkedAt": null}
                    """,
                    JsonCompareMode.STRICT));
  }
}
