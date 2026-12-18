package eu.bbmri_eric.portal;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;

@Import(TestcontainersConfiguration.class)
@SpringBootTest(
    properties = {
      "portal.biobank.name=Test Biobank",
      "portal.biobank.directory-id=bbmri-eric:ID:CZ_TEST",
      "portal.oidc.authority=https://login.example.org",
      "portal.oidc.client-id=biobank-portal",
      "portal.directory.verify-biobank=false",
      "portal.collections.import-on-startup=false"
    })
class BiobankPortalApplicationIT {

  @Test
  void contextLoads() {}
}
