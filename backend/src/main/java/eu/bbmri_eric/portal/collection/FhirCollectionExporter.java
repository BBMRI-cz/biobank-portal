package eu.bbmri_eric.portal.collection;

import java.io.IOException;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.jspecify.annotations.NonNull;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionalEventListener;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.SerializationFeature;

@Component
public class FhirCollectionExporter implements ApplicationRunner {

  private static final Logger log = LoggerFactory.getLogger(FhirCollectionExporter.class);

  static final Map<String, String> MATERIALS =
      Map.ofEntries(
          Map.entry("BUFFY_COAT", "BuffyCoat"),
          Map.entry("CELL_LINES", "ImmortalizedCellLine"),
          Map.entry("DNA", "DNA"),
          Map.entry("FECES", "Faeces"),
          Map.entry("MICRO_RNA", "RNA"),
          Map.entry("NASAL_SWAB", "Swab"),
          Map.entry("PATHOGEN", "IsolatedMicrobe"),
          Map.entry("PERIPHERAL_BLOOD_CELLS", "Blood"),
          Map.entry("PLASMA", "Plasma"),
          Map.entry("RNA", "RNA"),
          Map.entry("SALIVA", "Saliva"),
          Map.entry("SERUM", "Serum"),
          Map.entry("THROAT_SWAB", "Swab"),
          Map.entry("TISSUE_FROZEN", "TissueFrozen"),
          Map.entry("TISSUE_PARAFFIN_EMBEDDED", "TissueFFPE"),
          Map.entry("TISSUE_STAINED", "TissueFFPE"),
          Map.entry("URINE", "Urine"),
          Map.entry("WHOLE_BLOOD", "Blood"));

  static final Map<String, String> DESIGNS =
      Map.ofEntries(
          Map.entry("BIRTH_COHORT", "BirthCohort"),
          Map.entry("CASE_CONTROL", "CaseControl"),
          Map.entry("CROSS_SECTIONAL", "CrossSectional"),
          Map.entry("DISEASE_SPECIFIC", "DiseaseSpecificCohort"),
          Map.entry("LONGITUDINAL", "LongitudinalCohort"),
          Map.entry("POPULATION_BASED", "PopulationBasedCohort"),
          Map.entry("QUALITY_CONTROL", "QualityControl"),
          Map.entry("RD", "RareDiseaseCollection"),
          Map.entry("TWIN_STUDY", "TwinStudy"));

  static final List<Map.Entry<String, String>> DATASET_TYPES =
      List.of(
          Map.entry("Clinical dataset", "Clinical"),
          Map.entry("Biochemical dataset", "Biochemical"),
          Map.entry("Genomic dataset", "Genomic"),
          Map.entry("Proteomic dataset", "Proteomic"),
          Map.entry("Metabolomic dataset", "Metabolomic"),
          Map.entry("Physiological dataset", "Physiological"),
          Map.entry("Psychological dataset", "Psychological"),
          Map.entry("Lifestyle dataset", "LifeStyle"),
          Map.entry("Environmental dataset", "Environmental"),
          Map.entry("Body image", "BodyImage"),
          Map.entry("Whole slide image", "WholeSlideImage"),
          Map.entry("Photo image", "PhotoImage"),
          Map.entry("Genealogical records", "GenealogicalRecords"));

  private final CollectionService service;
  private final CollectionProperties properties;
  private final ObjectMapper objectMapper;

  FhirCollectionExporter(
      CollectionService service, CollectionProperties properties, ObjectMapper objectMapper) {
    this.service = service;
    this.properties = properties;
    this.objectMapper = objectMapper.rebuild().enable(SerializationFeature.INDENT_OUTPUT).build();
  }

  @Override
  public void run(@NonNull ApplicationArguments args) {
    export();
  }

  @TransactionalEventListener(fallbackExecution = true)
  void onCollectionsChanged(CollectionsChangedEvent event) {
    export();
  }

  public synchronized void export() {
    Path target = properties.fhirExportPath();
    if (target == null) {
      return;
    }
    String biobankId = null;
    List<FhirCollection> collections = new ArrayList<>();
    for (ExportedCollection collection : service.exportable()) {
      biobankId = collection.biobankId();
      collections.add(toFhir(collection));
    }
    try {
      write(target, objectMapper.writeValueAsBytes(collections));
      log.info("Exported {} collections for the fhir-module to {}", collections.size(), target);
    } catch (IOException e) {
      log.error("Could not export the collections of {} to {}", biobankId, target, e);
    }
  }

  static FhirCollection toFhir(ExportedCollection collection) {
    CollectionData data = collection.data();
    Contact contact = data.contact();
    boolean nonHuman = data.types().contains("NON_HUMAN");
    return new FhirCollection(
        collection.id(),
        collection.biobankId(),
        data.name(),
        contact == null ? "" : orEmpty(contact.firstName()),
        contact == null ? "" : orEmpty(contact.lastName()),
        contact == null ? "" : orEmpty(contact.email()),
        data.country(),
        data.acronym(),
        data.url(),
        data.description(),
        DATASET_TYPES.stream()
            .filter(entry -> data.dataCategories().contains(entry.getKey()))
            .map(Map.Entry::getValue)
            .findFirst()
            .orElse(null),
        nonHuman ? null : "Human",
        mapped(data.types(), DESIGNS, null),
        mapped(data.materials(), MATERIALS, "Other"));
  }

  private static List<String> mapped(
      List<String> codes, Map<String, String> mapping, String fallback) {
    Set<String> values = new LinkedHashSet<>();
    for (String code : codes) {
      String value = mapping.getOrDefault(code, fallback);
      if (value != null) {
        values.add(value);
      }
    }
    if (values.isEmpty() && fallback != null) {
      values.add(fallback);
    }
    return List.copyOf(values);
  }

  private static String orEmpty(String value) {
    return value == null ? "" : value;
  }

  private static void write(Path target, byte[] content) throws IOException {
    Path directory = target.toAbsolutePath().getParent();
    Files.createDirectories(directory);
    Path temporary = Files.createTempFile(directory, ".collections-", ".json");
    try {
      Files.write(temporary, content);
      try {
        Files.move(
            temporary, target, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
      } catch (AtomicMoveNotSupportedException e) {
        Files.move(temporary, target, StandardCopyOption.REPLACE_EXISTING);
      }
    } finally {
      Files.deleteIfExists(temporary);
    }
  }
}
