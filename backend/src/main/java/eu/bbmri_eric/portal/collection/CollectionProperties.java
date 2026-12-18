package eu.bbmri_eric.portal.collection;

import java.nio.file.Path;
import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

@ConfigurationProperties("portal.collections")
public record CollectionProperties(
    @DefaultValue("true") boolean importOnStartup,
    @DefaultValue("1h") Duration importInterval,
    Path fhirExportPath) {}
