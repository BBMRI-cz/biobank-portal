package eu.bbmri_eric.portal.collection;

import static eu.bbmri_eric.portal.collection.CollectionFixtures.BIOBANK;
import static eu.bbmri_eric.portal.collection.CollectionFixtures.CODE_LISTS;
import static eu.bbmri_eric.portal.collection.CollectionFixtures.SERUM;
import static eu.bbmri_eric.portal.collection.CollectionFixtures.data;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import eu.bbmri_eric.portal.collection.CollectionViews.Detail;
import eu.bbmri_eric.portal.collection.CollectionViews.Summary;
import eu.bbmri_eric.portal.config.SecurityConfig;
import eu.bbmri_eric.portal.user.CurrentUser;
import eu.bbmri_eric.portal.user.UserRole;
import eu.bbmri_eric.portal.user.UserService;
import jakarta.servlet.http.HttpServletRequest;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.AuthenticationManagerResolver;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.JwtRequestPostProcessor;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(CollectionController.class)
@Import(SecurityConfig.class)
class CollectionControllerTest {

  private static final String SUBJECT = "jana@lifescience-ri.eu";
  private static final JwtRequestPostProcessor BIOBANKER =
      jwt()
          .jwt(token -> token.subject(SUBJECT))
          .authorities(new SimpleGrantedAuthority("ROLE_BIOBANKER"));
  private static final JwtRequestPostProcessor NO_ROLE = jwt();

  private static final String BODY =
      """
      {
        "version": 3,
        "name": "Serum",
        "description": "Samples of Serum",
        "country": "CZ",
        "contactId": "bbmri-eric:contactID:CZ_TEST",
        "types": ["SAMPLE"],
        "dataCategories": ["Biological samples"],
        "orderOfMagnitude": "2",
        "materials": ["SERUM"]
      }
      """;

  private static final Detail DETAIL =
      new Detail(
          SERUM,
          BIOBANK,
          null,
          false,
          false,
          false,
          CollectionStatus.SYNCED,
          3,
          data("Serum"),
          null,
          null,
          null,
          null,
          Instant.parse("2026-12-09T10:00:00Z"),
          List.of());

  @Autowired MockMvc mvc;

  @MockitoBean AuthenticationManagerResolver<HttpServletRequest> authenticationManagerResolver;
  @MockitoBean CollectionService service;
  @MockitoBean CollectionImporter importer;
  @MockitoBean CollectionDirectory directory;
  @MockitoBean UserService users;

  @Test
  void requiresLogin() throws Exception {
    mvc.perform(get("/api/collections")).andExpect(status().isUnauthorized());

    verifyNoInteractions(service);
  }

  @Test
  void requiresTheBiobankerRole() throws Exception {
    mvc.perform(get("/api/collections").with(NO_ROLE)).andExpect(status().isForbidden());
    mvc.perform(
            put("/api/collections/" + SERUM)
                .with(NO_ROLE)
                .contentType(MediaType.APPLICATION_JSON)
                .content(BODY))
        .andExpect(status().isForbidden());

    verifyNoInteractions(service);
  }

  @Test
  void listsTheCollections() throws Exception {
    when(service.biobankId()).thenReturn(BIOBANK);
    when(service.list())
        .thenReturn(
            List.of(
                new Summary(
                    SERUM,
                    "Serum",
                    null,
                    "2",
                    List.of("SERUM"),
                    false,
                    CollectionStatus.EDITED,
                    "Jana",
                    null)));
    when(importer.lastResult())
        .thenReturn(
            new CollectionImporter.ImportResult(
                Instant.parse("2026-12-09T10:00:00Z"), true, 1, null));

    mvc.perform(get("/api/collections").with(BIOBANKER))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.biobankId").value(BIOBANK))
        .andExpect(jsonPath("$.collections[0].id").value(SERUM))
        .andExpect(jsonPath("$.collections[0].status").value("EDITED"))
        .andExpect(jsonPath("$.lastImport.successful").value(true));
  }

  @Test
  void returnsADetail() throws Exception {
    when(service.get(SERUM)).thenReturn(DETAIL);

    mvc.perform(get("/api/collections/" + SERUM).with(BIOBANKER))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.directory.name").value("Serum"))
        .andExpect(jsonPath("$.version").value(3));
  }

  @Test
  void answersNotFoundForCollectionsOfOtherBiobanks() throws Exception {
    String other = "bbmri-eric:ID:CZ_OTHER:collection:X";
    when(service.get(other)).thenThrow(new CollectionNotFoundException(other));

    mvc.perform(get("/api/collections/" + other).with(BIOBANKER)).andExpect(status().isNotFound());
  }

  @Test
  void updatesACollectionAsTheSignedInUser() throws Exception {
    when(directory.codeLists()).thenReturn(CODE_LISTS);
    when(users.find(SUBJECT))
        .thenReturn(
            Optional.of(new CurrentUser(SUBJECT, "Jana Nováková", Set.of(UserRole.BIOBANKER))));
    when(service.update(eq(SERUM), any(), eq(CODE_LISTS), eq(SUBJECT), eq("Jana Nováková")))
        .thenReturn(DETAIL);

    mvc.perform(
            put("/api/collections/" + SERUM)
                .with(BIOBANKER)
                .contentType(MediaType.APPLICATION_JSON)
                .content(BODY))
        .andExpect(status().isOk());

    verify(service)
        .update(
            eq(SERUM),
            eq(
                new CollectionUpdate(
                    3L,
                    "Serum",
                    null,
                    "Samples of Serum",
                    null,
                    "CZ",
                    "bbmri-eric:contactID:CZ_TEST",
                    List.of("SAMPLE"),
                    List.of("Biological samples"),
                    "2",
                    null,
                    null,
                    List.of("SERUM"),
                    null,
                    null,
                    null,
                    null,
                    null)),
            eq(CODE_LISTS),
            eq(SUBJECT),
            eq("Jana Nováková"));
  }

  @Test
  void rejectsInvalidFieldsWithErrors() throws Exception {
    when(directory.codeLists()).thenReturn(CODE_LISTS);
    when(service.update(eq(SERUM), any(), any(), any(), any()))
        .thenThrow(new InvalidCollectionException(Map.of("name", "is required")));

    mvc.perform(
            put("/api/collections/" + SERUM)
                .with(BIOBANKER)
                .contentType(MediaType.APPLICATION_JSON)
                .content(BODY))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.errors.name").value("is required"));
  }

  @Test
  void answersConflictForStaleVersions() throws Exception {
    when(directory.codeLists()).thenReturn(CODE_LISTS);
    when(service.update(eq(SERUM), any(), any(), any(), any()))
        .thenThrow(new StaleCollectionException(SERUM));

    mvc.perform(
            put("/api/collections/" + SERUM)
                .with(BIOBANKER)
                .contentType(MediaType.APPLICATION_JSON)
                .content(BODY))
        .andExpect(status().isConflict());
  }

  @Test
  void answersServiceUnavailableWithoutTheDirectory() throws Exception {
    when(directory.codeLists()).thenThrow(new DirectoryUnavailableException("down", null));

    mvc.perform(
            put("/api/collections/" + SERUM)
                .with(BIOBANKER)
                .contentType(MediaType.APPLICATION_JSON)
                .content(BODY))
        .andExpect(status().isServiceUnavailable());

    verifyNoInteractions(service);
  }

  @Test
  void discardsAnEdit() throws Exception {
    when(service.discardEdit(SERUM, 3L, SUBJECT, SUBJECT)).thenReturn(DETAIL);

    mvc.perform(delete("/api/collections/" + SERUM + "/edit").param("version", "3").with(BIOBANKER))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.status").value("SYNCED"));
  }

  @Test
  void createsACollection() throws Exception {
    when(directory.codeLists()).thenReturn(CODE_LISTS);
    when(service.create(any(), eq(CODE_LISTS), eq(SUBJECT), eq(SUBJECT))).thenReturn(DETAIL);

    mvc.perform(
            post("/api/collections")
                .with(BIOBANKER)
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    """
                    {"idSuffix": "Plasma", "name": "Plasma"}
                    """))
        .andExpect(status().isCreated())
        .andExpect(jsonPath("$.id").value(SERUM));
  }

  @Test
  void withdrawsAndRestoresACollection() throws Exception {
    when(service.withdraw(SERUM, 3L, SUBJECT, SUBJECT)).thenReturn(DETAIL);
    when(service.restore(SERUM, 4L, SUBJECT, SUBJECT)).thenReturn(DETAIL);

    mvc.perform(
            post("/api/collections/" + SERUM + "/withdraw").param("version", "3").with(BIOBANKER))
        .andExpect(status().isOk());
    mvc.perform(
            post("/api/collections/" + SERUM + "/restore").param("version", "4").with(BIOBANKER))
        .andExpect(status().isOk());
  }

  @Test
  void answersConflictForActionsThatAreNotAllowed() throws Exception {
    when(service.restore(SERUM, 3L, SUBJECT, SUBJECT))
        .thenThrow(new CollectionActionException("This collection is not withdrawn."));

    mvc.perform(
            post("/api/collections/" + SERUM + "/restore").param("version", "3").with(BIOBANKER))
        .andExpect(status().isConflict())
        .andExpect(jsonPath("$.detail").value("This collection is not withdrawn."));
  }
}
