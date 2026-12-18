package eu.bbmri_eric.portal.biobank;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.jsonPath;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import java.net.URI;
import java.time.Duration;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

class DirectoryClientTest {

  private static final String URL = "https://directory.example.org/graphql";
  private static final String ID = "bbmri-eric:ID:CZ_MMCI";

  private MockRestServiceServer server;
  private DirectoryClient client;

  @BeforeEach
  void setUp() {
    RestClient.Builder builder = RestClient.builder();
    server = MockRestServiceServer.bindTo(builder).build();
    client = new DirectoryClient(timeout -> builder);
  }

  @Test
  void findsExistingBiobank() {
    server
        .expect(requestTo(URL))
        .andExpect(method(HttpMethod.POST))
        .andExpect(jsonPath("$.variables.id").value(ID))
        .andRespond(
            withSuccess(
                "{\"data\":{\"Biobanks\":[{\"id\":\"" + ID + "\"}]}}", MediaType.APPLICATION_JSON));

    assertThat(client.biobankExists(URI.create(URL), Duration.ofSeconds(1), ID)).isTrue();
    server.verify();
  }

  @Test
  void reportsMissingBiobank() {
    server
        .expect(requestTo(URL))
        .andRespond(withSuccess("{\"data\":{}}", MediaType.APPLICATION_JSON));

    assertThat(client.biobankExists(URI.create(URL), Duration.ofSeconds(1), ID)).isFalse();
  }

  @Test
  void throwsOnGraphQlErrors() {
    server
        .expect(requestTo(URL))
        .andRespond(
            withSuccess("{\"errors\":[{\"message\":\"boom\"}]}", MediaType.APPLICATION_JSON));

    assertThatThrownBy(() -> client.biobankExists(URI.create(URL), Duration.ofSeconds(1), ID))
        .isInstanceOf(RestClientException.class);
  }

  @Test
  void derivesTheOntologiesEndpoint() {
    assertThat(
            DirectoryClient.ontologiesUri(
                URI.create("https://directory.example.org/ERIC/directory/graphql")))
        .isEqualTo(URI.create("https://directory.example.org/DirectoryOntologies/graphql"));
  }

  @Test
  void throwsOnServerError() {
    server.expect(requestTo(URL)).andRespond(withServerError());

    assertThatThrownBy(() -> client.biobankExists(URI.create(URL), Duration.ofSeconds(1), ID))
        .isInstanceOf(RestClientException.class);
  }
}
