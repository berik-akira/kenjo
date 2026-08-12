package kz.kenjo.agent;

import kz.kenjo.agent.protocol.AgentCommand;
import kz.kenjo.domain.event.SessionEvents;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionalEventListener;

/**
 * Переводит события сессии в команды агенту.
 *
 * <p>Все слушатели работают в фазе AFTER_COMMIT. Это принципиально: отправь мы
 * UNLOCK внутри транзакции, откат оставил бы игрока за разблокированной машиной
 * без оплаченной сессии — деньги не списаны, а играть можно.
 */
@Component
@RequiredArgsConstructor
public class AgentNotifier {

  private final AgentRegistry registry;

  @TransactionalEventListener
  public void onStarted(SessionEvents.Started event) {
    registry.send(event.workstationId(), AgentCommand.unlock(event.sessionId(), null));
  }

  @TransactionalEventListener
  public void onFinished(SessionEvents.Finished event) {
    registry.send(event.workstationId(), AgentCommand.lock(event.reason()));
  }

  @TransactionalEventListener
  public void onPaused(SessionEvents.Paused event) {
    registry.send(event.workstationId(), AgentCommand.lock("paused"));
  }

  @TransactionalEventListener
  public void onResumed(SessionEvents.Resumed event) {
    registry.send(event.workstationId(), AgentCommand.unlock(event.sessionId(), null));
  }
}
