package eu.bbmri_eric.portal.clientconfig;

import eu.bbmri_eric.portal.biobank.DirectoryStatus;
import eu.bbmri_eric.portal.setting.Settings;

record ClientConfig(Biobank biobank, Oidc oidc) {

  record Biobank(String name, String directoryId, DirectoryStatus directoryStatus) {}

  record Oidc(String authority, String clientId, String scope) {}

  static ClientConfig from(Settings settings, DirectoryStatus directoryStatus) {
    return new ClientConfig(
        new Biobank(settings.biobankName(), settings.biobankDirectoryId(), directoryStatus),
        new Oidc(settings.oidcAuthority(), settings.oidcClientId(), settings.oidcScope()));
  }
}
