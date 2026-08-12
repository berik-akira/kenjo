package kz.kenjo.service.exception;

/** Состояние не позволяет выполнить операцию: ПК занят, бронь пересекается и т.п. */
public class ConflictException extends DomainException {

  public ConflictException(String message) {
    super(message);
  }
}
