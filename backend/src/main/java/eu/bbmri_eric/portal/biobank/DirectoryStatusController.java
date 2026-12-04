package eu.bbmri_eric.portal.biobank;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/directory")
class DirectoryStatusController {

  private final BiobankDirectoryCheck directoryCheck;

  DirectoryStatusController(BiobankDirectoryCheck directoryCheck) {
    this.directoryCheck = directoryCheck;
  }

  @GetMapping("/status")
  DirectoryCheckResult status() {
    return directoryCheck.result();
  }
}
