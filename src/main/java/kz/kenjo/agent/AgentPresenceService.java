package kz.kenjo.agent;

import kz.kenjo.agent.protocol.AgentCommand;
import kz.kenjo.domain.GameSession;
import kz.kenjo.domain.SessionStatus;
import kz.kenjo.domain.TariffType;
import kz.kenjo.domain.Workstation;
import kz.kenjo.domain.WorkstationStatus;
import kz.kenjo.repository.GameSessionRepository;
import kz.kenjo.repository.WorkstationRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Отражает подключение и отпадание агента в состоянии машины. */
@Service
@RequiredArgsConstructor
@Slf4j
public class AgentPresenceService {

  private final WorkstationRepository workstations;
  private final GameSessionRepository sessions;

  /**
   * Агент подключился. Сервер — источник правды о том, что должно быть на экране:
   * агент мог перезагрузиться посреди оплаченной сессии, и тогда его надо сразу
   * вернуть в игру, а не блокировать.
   *
   * @return команда, которую следует отправить агенту немедленно
   */
  @Transactional
  public AgentCommand onConnect(Long workstationId) {
    Workstation workstation = workstations.findById(workstationId).orElse(null);
    if (workstation == null) {
      return AgentCommand.lock("unknown workstation");
    }
    if (workstation.getStatus() == WorkstationStatus.MAINTENANCE) {
      return AgentCommand.lock("maintenance");
    }

    GameSession open = sessions.findOpenByWorkstation(workstationId).orElse(null);
    if (open != null && open.getStatus() == SessionStatus.ACTIVE) {
      workstation.setStatus(WorkstationStatus.BUSY);
      return AgentCommand.unlock(open.getId(), remainingMinutes(open));
    }
    if (open != null) {
      workstation.setStatus(WorkstationStatus.LOCKED);
      return AgentCommand.lock("session paused");
    }
    workstation.setStatus(WorkstationStatus.FREE);
    return AgentCommand.lock("no active session");
  }

  @Transactional
  public void onDisconnect(Long workstationId) {
    workstations
        .findById(workstationId)
        .ifPresent(
            workstation -> {
              // MAINTENANCE ставится вручную и не должен сбрасываться отпаданием агента.
              if (workstation.getStatus() != WorkstationStatus.MAINTENANCE) {
                workstation.setStatus(WorkstationStatus.OFFLINE);
              }
            });
    log.info("agent for workstation {} disconnected", workstationId);
  }

  /** Для пакета — сколько минут осталось; для почасового смысла не имеет. */
  private static Long remainingMinutes(GameSession session) {
    if (session.getTariff().getType() != TariffType.PACKAGE) {
      return null;
    }
    return Math.max(0L, session.getTariff().getPackageMinutes() - session.getBilledMinutes());
  }
}
