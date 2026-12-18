package eu.bbmri_eric.portal.collection;

import eu.bbmri_eric.portal.collection.CollectionViews.Detail;
import eu.bbmri_eric.portal.collection.CollectionViews.Listing;
import eu.bbmri_eric.portal.user.UserService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/collections")
class CollectionController {

  private final CollectionService service;
  private final CollectionImporter importer;
  private final CollectionDirectory directory;
  private final UserService users;

  CollectionController(
      CollectionService service,
      CollectionImporter importer,
      CollectionDirectory directory,
      UserService users) {
    this.service = service;
    this.importer = importer;
    this.directory = directory;
    this.users = users;
  }

  @GetMapping
  Listing list() {
    return new Listing(service.biobankId(), service.list(), importer.lastResult());
  }

  @PostMapping("/import")
  Listing importCollections() {
    CollectionImporter.ImportResult result = importer.importCollections();
    return new Listing(service.biobankId(), service.list(), result);
  }

  @GetMapping("/code-lists")
  CodeLists codeLists() {
    return directory.codeLists();
  }

  @GetMapping("/{id}")
  Detail get(@PathVariable String id) {
    return service.get(id);
  }

  @PostMapping
  @ResponseStatus(HttpStatus.CREATED)
  Detail create(@RequestBody CollectionCreate create, Authentication auth) {
    return service.create(create, directory.codeLists(), auth.getName(), userName(auth));
  }

  @PostMapping("/{id}/withdraw")
  Detail withdraw(@PathVariable String id, @RequestParam Long version, Authentication auth) {
    return service.withdraw(id, version, auth.getName(), userName(auth));
  }

  @PostMapping("/{id}/restore")
  Detail restore(@PathVariable String id, @RequestParam Long version, Authentication auth) {
    return service.restore(id, version, auth.getName(), userName(auth));
  }

  @PutMapping("/{id}")
  Detail update(
      @PathVariable String id, @RequestBody CollectionUpdate update, Authentication auth) {
    return service.update(id, update, directory.codeLists(), auth.getName(), userName(auth));
  }

  @DeleteMapping("/{id}/edit")
  Detail discardEdit(@PathVariable String id, @RequestParam Long version, Authentication auth) {
    return service.discardEdit(id, version, auth.getName(), userName(auth));
  }

  private String userName(Authentication auth) {
    return users.find(auth.getName()).map(user -> user.username()).orElse(auth.getName());
  }

  @ExceptionHandler(CollectionNotFoundException.class)
  ProblemDetail notFound(CollectionNotFoundException e) {
    return ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, e.getMessage());
  }

  @ExceptionHandler(StaleCollectionException.class)
  ProblemDetail stale(StaleCollectionException e) {
    return ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, e.getMessage());
  }

  @ExceptionHandler(CollectionActionException.class)
  ProblemDetail notAllowed(CollectionActionException e) {
    return ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, e.getMessage());
  }

  @ExceptionHandler(InvalidCollectionException.class)
  ProblemDetail invalid(InvalidCollectionException e) {
    ProblemDetail problem =
        ProblemDetail.forStatusAndDetail(
            HttpStatus.BAD_REQUEST, "Some fields of the collection are invalid.");
    problem.setProperty("errors", e.errors());
    return problem;
  }

  @ExceptionHandler(DirectoryUnavailableException.class)
  ProblemDetail directoryUnavailable(DirectoryUnavailableException e) {
    return ProblemDetail.forStatusAndDetail(
        HttpStatus.SERVICE_UNAVAILABLE,
        "The BBMRI-ERIC Directory is not reachable right now. Try again later.");
  }
}
