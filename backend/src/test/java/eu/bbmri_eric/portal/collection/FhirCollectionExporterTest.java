package eu.bbmri_eric.portal.collection;

import static eu.bbmri_eric.portal.collection.CollectionFixtures.BIOBANK;
import static eu.bbmri_eric.portal.collection.CollectionFixtures.SERUM;
import static eu.bbmri_eric.portal.collection.CollectionFixtures.data;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

class FhirCollectionExporterTest {

  private final CollectionService service = mock(CollectionService.class);
  private final JsonMapper mapper = new JsonMapper();

  private FhirCollectionExporter exporter(Path target) {
    return new FhirCollectionExporter(
        service, new CollectionProperties(true, Duration.ofHours(1), target), mapper);
  }

  @Test
  void writesTheCollectionsInTheFhirModuleFormat(@TempDir Path directory) throws Exception {
    Path target = directory.resolve("fhir/default_sample_collection.json");
    CollectionData data =
        new CollectionData(
            "Serum",
            "SER",
            "Serum samples",
            "https://example.org",
            "CZ",
            CollectionFixtures.EVA,
            List.of("SAMPLE", "CASE_CONTROL"),
            List.of("Biological samples", "Clinical dataset"),
            "2",
            null,
            null,
            List.of("SERUM", "WHOLE_BLOOD", "NAV"),
            List.of(),
            List.of(),
            null,
            null,
            null);
    when(service.exportable()).thenReturn(List.of(new ExportedCollection(SERUM, BIOBANK, data)));

    exporter(target).export();

    JsonNode written = mapper.readTree(Files.readString(target));
    assertThat(written).hasSize(1);
    JsonNode collection = written.get(0);
    assertThat(collection.get("identifier").asString()).isEqualTo(SERUM);
    assertThat(collection.get("managing_biobank_id").asString()).isEqualTo(BIOBANK);
    assertThat(collection.get("name").asString()).isEqualTo("Serum");
    assertThat(collection.get("alias").asString()).isEqualTo("SER");
    assertThat(collection.get("contact_name").asString()).isEqualTo("Eva");
    assertThat(collection.get("contact_surname").asString()).isEqualTo("Nová");
    assertThat(collection.get("contact_email").asString()).isEqualTo("eva@example.org");
    assertThat(collection.get("country").asString()).isEqualTo("CZ");
    assertThat(collection.get("dataset_type").asString()).isEqualTo("Clinical");
    assertThat(collection.get("sample_source").asString()).isEqualTo("Human");
    assertThat(collection.get("collection_design").valueStream().map(JsonNode::asString))
        .containsExactly("CaseControl");
    assertThat(collection.get("material_types").valueStream().map(JsonNode::asString))
        .containsExactly("Other", "Serum", "Blood");
    try (var files = Files.list(target.getParent())) {
      assertThat(files).containsExactly(target);
    }
  }

  @Test
  void fallsBackToOtherMaterialAndLeavesOutUnknownValues() {
    CollectionData data =
        new CollectionData(
            "Mice",
            null,
            "Mouse tissue",
            null,
            "CZ",
            null,
            List.of("NON_HUMAN"),
            List.of("Biological samples"),
            "1",
            null,
            null,
            List.of(),
            List.of(),
            List.of(),
            null,
            null,
            null);

    FhirCollection collection =
        FhirCollectionExporter.toFhir(new ExportedCollection(SERUM, BIOBANK, data));

    assertThat(collection.materialTypes()).containsExactly("Other");
    assertThat(collection.collectionDesign()).isEmpty();
    assertThat(collection.sampleSource()).isNull();
    assertThat(collection.datasetType()).isNull();
    assertThat(collection.contactName()).isEmpty();
  }

  @Test
  void replacesAnExistingFile(@TempDir Path directory) throws Exception {
    Path target = directory.resolve("collections.json");
    Files.writeString(target, "[{\"identifier\":\"old\"}]");
    when(service.exportable())
        .thenReturn(List.of(new ExportedCollection(SERUM, BIOBANK, data("Serum"))));

    exporter(target).export();

    assertThat(mapper.readTree(Files.readString(target)).get(0).get("identifier").asString())
        .isEqualTo(SERUM);
  }

  @Test
  void doesNothingWithoutAnExportPath() {
    exporter(null).export();

    verifyNoInteractions(service);
  }
}
