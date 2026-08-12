package kz.kenjo.scheduler;

import java.time.Clock;
import java.time.Instant;
import java.util.List;
import kz.kenjo.repository.GameSessionRepository;
import kz.kenjo.service.SessionService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * Списывает игровое время активных сессий.
 *
 * <p>Каждая сессия обрабатывается своей транзакцией: сбой на одной не должен
 * отменять тарификацию остальных. Пропущенный тик не теряет денег — списание
 * считается от накопленных минут, поэтому следующий тик доберёт пропущенное.
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class BillingScheduler {

  private final GameSessionRepository sessions;
  private final SessionService sessionService;
  private final Clock clock;

  @Scheduled(fixedDelayString = "${kenjo.billing.tick}")
  public void chargeActiveSessions() {
    Instant now = clock.instant();
    List<Long> ids = sessions.findActiveIds();
    if (ids.isEmpty()) {
      return;
    }

    int closed = 0;
    int failed = 0;
    for (Long id : ids) {
      try {
        if (sessionService.settleById(id, now)) {
          closed++;
        }
      } catch (OptimisticLockingFailureException e) {
        // Баланс правили параллельно (админ пополнил / другая сессия того же клиента).
        // Ничего не делаем: тик идемпотентен, следующий досчитает.
        failed++;
        log.debug("session {} settle collided, retry on next tick", id);
      } catch (RuntimeException e) {
        failed++;
        log.error("session {} settle failed", id, e);
      }
    }
    log.debug("billing tick: {} active, {} closed, {} deferred", ids.size(), closed, failed);
  }
}
