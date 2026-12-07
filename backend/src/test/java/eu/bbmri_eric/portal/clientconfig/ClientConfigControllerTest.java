package eu.bbmri_eric.portal.clientconfig;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import eu.bbmri_eric.portal.biobank.BiobankDirectoryCheck;
import eu.bbmri_eric.portal.biobank.DirectoryStatus;
import eu.bbmri_eric.portal.config.SecurityConfig;
import eu.bbmri_eric.portal.setting.SettingService;
import eu.bbmri_eric.portal.setting.Settings;
import jakarta.servlet.http.HttpServletRequest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.authentication.AuthenticationManagerResolver;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.json.JsonCompareMode;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(ClientConfigController.class)
@Import(SecurityConfig.class)
class ClientConfigControllerTest {

  @Autowired MockMvc mvc;

  @MockitoBean AuthenticationManagerResolver<HttpServletRequest> authenticationManagerResolver;

  @MockitoBean SettingService settings;
  @MockitoBean BiobankDirectoryCheck directoryCheck;

  @Test
  void returnsBiobankAndOidcConfigWithoutLogin() throws Exception {
    when(settings.get())
        .thenReturn(
            new Settings(
                "Test Biobank",
                "bbmri-eric:ID:CZ_TEST",
                "https://directory.example.org/graphql",
                10,
                true,
                "https://login.example.org",
                "biobank-portal",
                "openid profile email"));
    when(directoryCheck.status()).thenReturn(DirectoryStatus.NOT_FOUND);

    mvc.perform(get("/api/config"))
        .andExpect(status().isOk())
        .andExpect(
            content()
                .json(
                    """
                    {
                      "biobank": {
                        "name": "Test Biobank",
                        "directoryId": "bbmri-eric:ID:CZ_TEST",
                        "directoryStatus": "NOT_FOUND"
                      },
                      "oidc": {
                        "authority": "https://login.example.org",
                        "clientId": "biobank-portal",
                        "scope": "openid profile email"
                      }
                    }
                    """,
                    JsonCompareMode.STRICT));
  }
}
