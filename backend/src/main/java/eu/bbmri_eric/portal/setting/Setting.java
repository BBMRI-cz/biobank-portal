package eu.bbmri_eric.portal.setting;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;

@Entity
class Setting {

  @Id
  @Column(name = "setting_name")
  private String name;

  @Column(name = "setting_value", nullable = false)
  private String value;

  protected Setting() {}

  Setting(String name, String value) {
    this.name = name;
    this.value = value;
  }

  String getName() {
    return name;
  }

  String getValue() {
    return value;
  }

  void setValue(String value) {
    this.value = value;
  }
}
