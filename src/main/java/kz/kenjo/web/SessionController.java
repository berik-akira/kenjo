package kz.kenjo.web;

import jakarta.validation.Valid;
import java.util.List;
import kz.kenjo.domain.GameSession;
import kz.kenjo.service.SessionService;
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
@RequestMapping("/api/sessions")
@RequiredArgsConstructor
public class SessionController {

  private final SessionService sessions;
  private final ViewQueries views;

  /** Клиент может открыть сессию только себе — за других это делает администратор. */
  @PostMapping
  @ResponseStatus(HttpStatus.CREATED)
  @PreAuthorize("@accessGuard.isSelf(authentication, #request.customerId())")
  public Views.SessionView start(@Valid @RequestBody Requests.StartSession request) {
    GameSession session =
        sessions.start(request.workstationId(), request.customerId(), request.tariffId());
    // Отдельным чтением: представлению нужны связи, а транзакция старта уже закрыта.
    return views.session(session.getId());
  }

  @PostMapping("/{sessionId}/stop")
  @PreAuthorize("@accessGuard.ownsSession(authentication, #sessionId)")
  public Views.SessionView stop(@PathVariable Long sessionId) {
    sessions.stop(sessionId);
    return views.session(sessionId);
  }

  @PostMapping("/{sessionId}/pause")
  @PreAuthorize("@accessGuard.ownsSession(authentication, #sessionId)")
  public Views.SessionView pause(@PathVariable Long sessionId) {
    sessions.pause(sessionId);
    return views.session(sessionId);
  }

  @PostMapping("/{sessionId}/resume")
  @PreAuthorize("@accessGuard.ownsSession(authentication, #sessionId)")
  public Views.SessionView resume(@PathVariable Long sessionId) {
    sessions.resume(sessionId);
    return views.session(sessionId);
  }

  /**
   * Картина по всему залу — только персоналу. Включает сессии на паузе:
   * машина под ними занята, и возобновить их надо откуда-то уметь.
   */
  @GetMapping("/open")
  @PreAuthorize("hasRole('ADMIN')")
  public List<Views.SessionView> open() {
    return views.openSessions();
  }

  @GetMapping("/{sessionId}")
  @PreAuthorize("@accessGuard.ownsSession(authentication, #sessionId)")
  public Views.SessionView get(@PathVariable Long sessionId) {
    return views.session(sessionId);
  }
}
