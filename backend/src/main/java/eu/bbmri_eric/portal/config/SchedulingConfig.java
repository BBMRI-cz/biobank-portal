git add backend/src/main/java/eu/bbmri_eric/portal/biobank/DirectoryClient.java \
    backend/src/test/java/eu/bbmri_eric/portal/biobank/DirectoryClientTest.java
    git commit -m "refactor(backend): expose a generic Directory GraphQL query" package eu.bbmri_eric.portal.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

@Configuration
@EnableScheduling
class SchedulingConfig {}
