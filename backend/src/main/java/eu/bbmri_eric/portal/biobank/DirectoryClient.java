package eu.bbmri_eric.portal.biobank;

import java.net.URI;
import java.net.http.HttpClient;
import java.time.Duration;
import java.util.Map;
import java.util.function.Function;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import tools.jackson.databind.JsonNode;

@Component
public class DirectoryClient {

  private static final String BIOBANK_QUERY =
      "query Biobank($id: String) { Biobanks(filter: {id: {equals: [$id]}}) { id } }";

  private final Function<Duration, RestClient.Builder> builders;

  @Autowired
  public DirectoryClient() {
    this(timeout -> RestClient.builder().requestFactory(requestFactory(timeout)));
  }

  DirectoryClient(Function<Duration, RestClient.Builder> builders) {
    this.builders = builders;
  }

  public boolean biobankExists(URI url, Duration timeout, String directoryId) {
    JsonNode response =
        builders
            .apply(timeout)
            .build()
            .post()
            .uri(url)
            .contentType(MediaType.APPLICATION_JSON)
            .accept(MediaType.APPLICATION_JSON)
            .body(Map.of("query", BIOBANK_QUERY, "variables", Map.of("id", directoryId)))
            .retrieve()
            .body(JsonNode.class);
    if (response == null || response.has("errors") || !response.has("data")) {
      throw new RestClientException("Unexpected response from the Directory: " + response);
    }
    for (JsonNode biobank : response.path("data").path("Biobanks")) {
      if (directoryId.equals(biobank.path("id").asString())) {
        return true;
      }
    }
    return false;
  }

  private static JdkClientHttpRequestFactory requestFactory(Duration timeout) {
    HttpClient httpClient = HttpClient.newBuilder().connectTimeout(timeout).build();
    JdkClientHttpRequestFactory factory = new JdkClientHttpRequestFactory(httpClient);
    factory.setReadTimeout(timeout);
    return factory;
  }
}
