package kz.kenjo.domain;

public enum BookingStatus {
  ACTIVE,
  CANCELLED,
  /** Клиент пришёл, бронь превращена в сессию. */
  FULFILLED,
  /** Клиент не пришёл, окно брони прошло. */
  EXPIRED
}
