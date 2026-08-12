package kz.kenjo.web;

import jakarta.validation.Valid;
import java.util.List;
import kz.kenjo.service.WorkstationService;
import kz.kenjo.web.dto.Requests;
import kz.kenjo.web.dto.Views;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
public class WorkstationController {

  private final WorkstationService workstations;
  private final ViewQueries views;

  /** Ответ содержит токен агента — единственный момент, когда он показывается. */
  @PostMapping("/api/clubs/{clubId}/workstations")
  @ResponseStatus(HttpStatus.CREATED)
  @PreAuthorize("hasRole('ADMIN')")
  public Views.WorkstationCreatedView create(
      @PathVariable Long clubId, @Valid @RequestBody Requests.CreateWorkstation request) {
    return Views.WorkstationCreatedView.of(
        workstations.create(clubId, request.number(), request.zone()));
  }

  @GetMapping("/api/clubs/{clubId}/workstations")
  public List<Views.WorkstationView> list(@PathVariable Long clubId) {
    return views.workstations(clubId);
  }

  @GetMapping("/api/workstations/{workstationId}")
  public Views.WorkstationView get(@PathVariable Long workstationId) {
    return views.workstation(workstationId);
  }

  @PostMapping("/api/workstations/{workstationId}/agent-token")
  @PreAuthorize("hasRole('ADMIN')")
  public Views.WorkstationCreatedView rotateToken(@PathVariable Long workstationId) {
    return Views.WorkstationCreatedView.of(workstations.rotateAgentToken(workstationId));
  }

  @PostMapping("/api/workstations/{workstationId}/maintenance")
  @PreAuthorize("hasRole('ADMIN')")
  public Views.WorkstationView setMaintenance(
      @PathVariable Long workstationId, @Valid @RequestBody Requests.SetMaintenance request) {
    workstations.setMaintenance(workstationId, request.underMaintenance());
    return views.workstation(workstationId);
  }
}
