package kz.kenjo.web;

import jakarta.validation.Valid;
import kz.kenjo.service.ClubService;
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
@RequestMapping("/api/clubs")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
public class ClubController {

  private final ClubService clubs;

  @PostMapping
  @ResponseStatus(HttpStatus.CREATED)
  public Views.ClubView create(@Valid @RequestBody Requests.CreateClub request) {
    return Views.ClubView.of(clubs.create(request.name(), request.address()));
  }

  @GetMapping("/{clubId}")
  public Views.ClubView get(@PathVariable Long clubId) {
    return Views.ClubView.of(clubs.get(clubId));
  }
}
