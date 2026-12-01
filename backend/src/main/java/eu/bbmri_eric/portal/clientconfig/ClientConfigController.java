package eu.bbmri_eric.portal.clientconfig;

import eu.bbmri_eric.portal.biobank.BiobankDirectoryCheck;
import eu.bbmri_eric.portal.setting.SettingService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/config")
class ClientConfigController {

  private final SettingService settings;
  private final BiobankDirectoryCheck directoryCheck;

  ClientConfigController(SettingService settings, BiobankDirectoryCheck directoryCheck) {
    this.settings = settings;
    this.directoryCheck = directoryCheck;
  }

  @GetMapping
  ClientConfig config() {
    return ClientConfig.from(settings.get(), directoryCheck.status());
  }
}
