package eu.bbmri_eric.portal.collection;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.List;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record FhirCollection(
    String identifier,
    @JsonProperty("managing_biobank_id") String managingBiobankId,
    String name,
    @JsonProperty("contact_name") String contactName,
    @JsonProperty("contact_surname") String contactSurname,
    @JsonProperty("contact_email") String contactEmail,
    String country,
    String alias,
    String url,
    String description,
    @JsonProperty("dataset_type") String datasetType,
    @JsonProperty("sample_source") String sampleSource,
    @JsonProperty("collection_design") List<String> collectionDesign,
    @JsonProperty("material_types") List<String> materialTypes) {}
