package eu.bbmri_eric.portal.user;

import java.util.List;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

@ConfigurationProperties("portal.auth")
public record AuthProperties(@DefaultValue List<String> adminSubjects) {}
