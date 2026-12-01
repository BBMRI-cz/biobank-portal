package eu.bbmri_eric.portal.setting;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import eu.bbmri_eric.portal.config.SecurityConfig;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(SettingController.class)
@Import(SecurityConfig.class)
class SettingControllerTest {

  private static final Settings SETTINGS =
      new Settings(
          "Test Biobank",
          "bbmri-eric:ID:CZ_TEST",
          "https://directory.example.org/graphql",
          10,
          true,
          "https://login.example.org",
          "biobank-portal",
          "openid profile email");

  private static final String VALID_BODY =
      """
      {
        "biobankName": "Test Biobank",
        "biobankDirectoryId": "bbmri-eric:ID:CZ_TEST",
        "directoryUrl": "https://directory.example.org/graphql",
        "directoryTimeoutSeconds": 10,
        "directoryVerifyBiobank": true,
        "oidcAuthority": "https://login.example.org",
        "oidcClientId": "biobank-portal",
        "oidcScope": "openid profile email"
      }
      """;

  @Autowired MockMvc mvc;

  @MockitoBean SettingService service;

  @Test
  void requiresLoginToRead() throws Exception {
    mvc.perform(get("/api/settings")).andExpect(status().is4xxClientError());

    verifyNoInteractions(service);
  }

  @Test
  void requiresLoginToUpdate() throws Exception {
    mvc.perform(
            put("/api/settings")
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(VALID_BODY))
        .andExpect(status().is4xxClientError());

    verifyNoInteractions(service);
  }

  @Test
  void returnsSettings() throws Exception {
    when(service.get()).thenReturn(SETTINGS);

    mvc.perform(get("/api/settings").with(user("biobanker")))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.biobankDirectoryId").value("bbmri-eric:ID:CZ_TEST"))
        .andExpect(jsonPath("$.directoryTimeoutSeconds").value(10));
  }

  @Test
  void updatesSettings() throws Exception {
    when(service.update(any())).thenReturn(SETTINGS);

    mvc.perform(
            put("/api/settings")
                .with(user("biobanker"))
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(VALID_BODY))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.biobankName").value("Test Biobank"));

    verify(service).update(SETTINGS);
  }

  @Test
  void rejectsInvalidSettingsWithFieldErrors() throws Exception {
    mvc.perform(
            put("/api/settings")
                .with(user("biobanker"))
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    VALID_BODY
                        .replace("bbmri-eric:ID:CZ_TEST", "bbmri-eric:ID:AT_MUG")
                        .replace("\"biobankName\": \"Test Biobank\"", "\"biobankName\": \" \"")))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.errors.biobankDirectoryId").exists())
        .andExpect(jsonPath("$.errors.biobankName").exists());

    verifyNoInteractions(service);
  }

  @ParameterizedTest
  @ValueSource(
      strings = {"https://[", "https:///graphql", "ftp://directory.example.org", "directory"})
  void rejectsUnparsableUrls(String url) throws Exception {
    mvc.perform(
            put("/api/settings")
                .with(user("biobanker"))
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    VALID_BODY
                        .replace("https://directory.example.org/graphql", url)
                        .replace("https://login.example.org", url)))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.errors.directoryUrl").exists())
        .andExpect(jsonPath("$.errors.oidcAuthority").exists());

    verifyNoInteractions(service);
  }
}
