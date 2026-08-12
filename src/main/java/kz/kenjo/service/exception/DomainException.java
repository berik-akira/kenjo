package kz.kenjo.service.exception;

/** База для нарушений бизнес-правил. Отличается от технических сбоев — маппится в 4xx. */
public abstract class DomainException extends RuntimeException {

  protected DomainException(String message) {
    super(message);
  }
}
