package kz.kenjo.service.exception;

/** Неверная пара логин/пароль. Намеренно не уточняет, что именно не сошлось. */
public class AuthenticationFailedException extends DomainException {

  public AuthenticationFailedException() {
    super("invalid login or password");
  }
}
