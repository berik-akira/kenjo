package kz.kenjo.web;

import jakarta.validation.Valid;
import kz.kenjo.auth.CustomerAuthService;
import kz.kenjo.service.exception.ConflictException;
import kz.kenjo.web.dto.Requests;
import kz.kenjo.web.dto.Views;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

  private final CustomerAuthService auth;
  private final ViewQueries views;

  @PostMapping("/login")
  public Views.TokenView login(@Valid @RequestBody Requests.Login request) {
    return auth.login(request.login(), request.password());
  }

  /**
   * Профиль владельца токена. Админу по Basic отдавать нечего — за ним не стоит
   * клиент, поэтому явный отказ вместо падения на null.
   */
  @GetMapping("/me")
  public Views.CustomerView me(@AuthenticationPrincipal Jwt jwt) {
    if (jwt == null) {
      throw new ConflictException("/api/auth/me is only available to customer tokens");
    }
    return views.customer(Long.valueOf(jwt.getSubject()));
  }
}
