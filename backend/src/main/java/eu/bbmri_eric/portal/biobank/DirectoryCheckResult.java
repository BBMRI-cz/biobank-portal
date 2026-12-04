package eu.bbmri_eric.portal.biobank;

import java.time.Instant;
import org.jspecify.annotations.Nullable;

public record DirectoryCheckResult(DirectoryStatus status, @Nullable Instant checkedAt) {}
