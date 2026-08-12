package kz.kenjo.service.exception;

public class NotFoundException extends DomainException {

  public NotFoundException(String what, Object id) {
    super(what + " not found: " + id);
  }
}
