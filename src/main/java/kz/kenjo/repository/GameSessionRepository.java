package kz.kenjo.repository;

import java.util.List;
import java.util.Optional;
import kz.kenjo.domain.GameSession;
import kz.kenjo.domain.SessionStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface GameSessionRepository extends JpaRepository<GameSession, Long> {

  /**
   * Незакрытая сессия на машине. Уникальность гарантирует частичный индекс
   * uq_session_active_per_workstation, поэтому Optional здесь честный.
   */
  @Query(
      """
      select s from GameSession s
        join fetch s.customer
        join fetch s.tariff
        join fetch s.workstation
      where s.workstation.id = :workstationId
        and s.status in (kz.kenjo.domain.SessionStatus.ACTIVE, kz.kenjo.domain.SessionStatus.PAUSED)
      """)
  Optional<GameSession> findOpenByWorkstation(@Param("workstationId") Long workstationId);

  /**
   * Сессии под тарификацию — только ACTIVE: на паузе время не идёт.
   *
   * <p>Связи тянутся сразу: планировщик трогает и клиента, и тариф у каждой
   * строки — без fetch это N+1 на каждом тике.
   */
  @Query(
      """
      select s from GameSession s
        join fetch s.customer
        join fetch s.tariff
        join fetch s.workstation
      where s.status = kz.kenjo.domain.SessionStatus.ACTIVE
      """)
  List<GameSession> findActiveForBilling();

  /**
   * Все незакрытые сессии, включая приостановленные.
   *
   * <p>Именно это нужно карте зала и списку сессий: машина с сессией на паузе
   * по-прежнему занята, её нельзя отдать другому клиенту, а сессию надо уметь
   * возобновить. Отличается от {@link #findActiveForBilling()} намеренно —
   * биллингу пауза не интересна, интерфейсу интересна.
   */
  @Query(
      """
      select s from GameSession s
        join fetch s.customer
        join fetch s.tariff
        join fetch s.workstation
      where s.status in (kz.kenjo.domain.SessionStatus.ACTIVE, kz.kenjo.domain.SessionStatus.PAUSED)
      order by s.workstation.number
      """)
  List<GameSession> findOpenWithDetails();

  @Query(
      """
      select s from GameSession s
        join fetch s.workstation
        join fetch s.tariff
      where s.customer.id = :customerId
      order by s.startedAt desc
      """)
  List<GameSession> findHistoryByCustomer(@Param("customerId") Long customerId);

  @Query(
      """
      select s from GameSession s
        join fetch s.customer
        join fetch s.tariff
        join fetch s.workstation
      where s.id = :id
      """)
  Optional<GameSession> findByIdWithDetails(@Param("id") Long id);

  /**
   * Незакрытая сессия клиента, если он уже где-то сидит.
   *
   * <p>Машина тянется сразу: её номер уходит в текст отказа, чтобы администратор
   * видел, куда идти, а не абстрактный «конфликт».
   */
  @Query(
      """
      select s from GameSession s
        join fetch s.workstation
      where s.customer.id = :customerId
        and s.status in (kz.kenjo.domain.SessionStatus.ACTIVE, kz.kenjo.domain.SessionStatus.PAUSED)
      """)
  Optional<GameSession> findOpenByCustomer(@Param("customerId") Long customerId);

  /** Для проверки владения — без загрузки самой сессии. */
  @Query("select s.customer.id from GameSession s where s.id = :id")
  Optional<Long> findOwnerId(@Param("id") Long sessionId);

  /** Только идентификаторы: планировщик тарифицирует каждую сессию своей транзакцией. */
  @Query("select s.id from GameSession s where s.status = kz.kenjo.domain.SessionStatus.ACTIVE")
  List<Long> findActiveIds();

  List<GameSession> findAllByWorkstationIdAndStatus(Long workstationId, SessionStatus status);
}
