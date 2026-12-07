package eu.bbmri_eric.portal.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.client.ExpectedCount.once;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import eu.bbmri_eric.portal.setting.SettingService;
import eu.bbmri_eric.portal.setting.Settings;
import eu.bbmri_eric.portal.setting.SettingsUpdatedEvent;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

class OidcUserInfoServiceTest {

  private static final String ISSUER = "https://login.example.org/oidc/";
  private static final String DISCOVERY =
      "https://login.example.org/oidc/.well-known/openid-configuration";
  private static final String USERINFO = "https://login.example.org/oidc/userinfo";

  private final SettingService settings = mock(SettingService.class);
  private MockRestServiceServer server;
  private OidcUserInfoService service;

  @BeforeEach
  void setUp() {
    when(settings.get())
        .thenReturn(
            new Settings(
                "Test Biobank",
                "bbmri-eric:ID:CZ_TEST",
                "https://directory.example.org/graphql",
                10,
                false,
                ISSUER,
                "portal",
                "openid profile"));
    RestClient.Builder builder = RestClient.builder();
    server = MockRestServiceServer.bindTo(builder).build();
    service = new OidcUserInfoService(settings, builder);
  }

  private void expectDiscovery() {
    server
        .expect(once(), requestTo(DISCOVERY))
        .andRespond(
            withSuccess(
                "{\"issuer\": \"%s\", \"userinfo_endpoint\": \"%s\"}".formatted(ISSUER, USERINFO),
                MediaType.APPLICATION_JSON));
  }

  private void expectUserInfo(String token) {
    server
        .expect(once(), requestTo(USERINFO))
        .andExpect(header("Authorization", "Bearer " + token))
        .andRespond(
            withSuccess(
                """
                {"sub": "jana-sub", "given_name": "Jana", "family_name": "Nováková", "eduperson_entitlement": []}
                """,
                MediaType.APPLICATION_JSON));
  }

  @Test
  void discoversTheEndpointAndFetchesUserinfoOncePerToken() {
    expectDiscovery();
    expectUserInfo("token-1");

    assertThat(service.fetchUserInfo("token-1"))
        .get()
        .extracting(OidcUserInfo::fullName)
        .isEqualTo("Jana Nováková");
    assertThat(service.fetchUserInfo("token-1")).isPresent();

    server.verify();
  }

  @Test
  void retriesDiscoveryAfterAFailure() {
    server.expect(once(), requestTo(DISCOVERY)).andRespond(withServerError());
    expectDiscovery();
    expectUserInfo("token-1");

    assertThat(service.fetchUserInfo("token-1")).isEmpty();
    assertThat(service.fetchUserInfo("token-1")).isPresent();

    server.verify();
  }

  @Test
  void returnsNothingWhenUserinfoFails() {
    expectDiscovery();
    server.expect(once(), requestTo(USERINFO)).andRespond(withServerError());

    assertThat(service.fetchUserInfo("token-1")).isEmpty();

    server.verify();
  }

  @Test
  void discoversAgainAfterSettingsChange() {
    expectDiscovery();
    expectUserInfo("token-1");
    expectDiscovery();
    expectUserInfo("token-1");
    service.fetchUserInfo("token-1");

    service.onSettingsUpdated(new SettingsUpdatedEvent(settings.get()));

    assertThat(service.fetchUserInfo("token-1")).isPresent();
    server.verify();
  }

  @Test
  void skipsBlankTokens() {
    expectDiscovery();

    assertThat(service.fetchUserInfo(" ")).isEmpty();

    server.verify();
  }
}
