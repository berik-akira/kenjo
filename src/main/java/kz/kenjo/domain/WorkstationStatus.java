package kz.kenjo.domain;

public enum WorkstationStatus {
  /** Агент не на связи. */
  OFFLINE,
  /** Агент на связи, машина свободна. */
  FREE,
  /** Идёт оплаченная сессия. */
  BUSY,
  /** Агент на связи, но экран заблокирован (нет денег / нет сессии). */
  LOCKED,
  /** Выведена из оборота вручную. */
  MAINTENANCE
}
