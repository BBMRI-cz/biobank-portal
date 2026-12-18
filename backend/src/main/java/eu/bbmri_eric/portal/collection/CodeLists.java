package eu.bbmri_eric.portal.collection;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

public record CodeLists(
    List<Code> countries,
    List<Code> types,
    List<Code> dataCategories,
    List<Code> ordersOfMagnitude,
    List<Code> materials,
    List<Code> storageTemperatures,
    List<Code> sex,
    List<Code> ageUnits,
    List<Contact> contacts) {

  Map<String, Contact> contactsById() {
    return contacts.stream()
        .collect(Collectors.toMap(Contact::id, contact -> contact, (first, second) -> first));
  }
}
