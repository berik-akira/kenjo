package kz.kenjo.service;

import java.time.Instant;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import kz.kenjo.domain.GameSession;
import kz.kenjo.domain.Workstation;
import kz.kenjo.domain.WorkstationStatus;
import kz.kenjo.repository.AccountTxRepository;
import kz.kenjo.repository.GameSessionRepository;
import kz.kenjo.repository.WorkstationRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class ReportService {

  private final AccountTxRepository transactions;
  private final WorkstationRepository workstations;
  private final GameSessionRepository sessions;

  /**
   * Выручка за период, тиын. В журнале списания лежат со знаком минус,
   * поэтому наружу отдаём инверсию.
   */
  @Transactional(readOnly = true)
  public long revenue(Long clubId, Instant from, Instant to) {
    return -transactions.sumOfChargesByClub(clubId, from, to);
  }

  @Transactional(readOnly = true)
  public Map<WorkstationStatus, Long> occupancy(Long clubId) {
    Map<WorkstationStatus, Long> counts = new EnumMap<>(WorkstationStatus.class);
    for (WorkstationStatus status : WorkstationStatus.values()) {
      counts.put(status, 0L);
    }
    for (Workstation workstation : workstations.findAllByClubIdOrderByNumberAsc(clubId)) {
      counts.merge(workstation.getStatus(), 1L, Long::sum);
    }
    return counts;
  }

  /** Незакрытые сессии — вместе с паузами: занятую машину нельзя отдать другому. */
  @Transactional(readOnly = true)
  public List<GameSession> openSessions() {
    return sessions.findOpenWithDetails();
  }
}
