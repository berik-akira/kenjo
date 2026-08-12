package kz.kenjo.domain.event;

/**
 * События жизненного цикла сессии.
 *
 * <p>Существуют, чтобы отвязать команды агенту от транзакции. Слушатели
 * подписываются через {@code @TransactionalEventListener(phase = AFTER_COMMIT)}:
 * иначе откат транзакции оставил бы ПК разблокированным без оплаченной сессии.
 */
public final class SessionEvents {

  private SessionEvents() {}

  public record Started(Long sessionId, Long workstationId, Long customerId) {}

  public record Finished(Long sessionId, Long workstationId, String reason) {}

  public record Paused(Long sessionId, Long workstationId) {}

  public record Resumed(Long sessionId, Long workstationId) {}
}
