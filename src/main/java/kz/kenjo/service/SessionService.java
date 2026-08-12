package kz.kenjo.service;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalTime;
import java.time.temporal.ChronoUnit;
import kz.kenjo.domain.Customer;
import kz.kenjo.domain.GameSession;
import kz.kenjo.domain.SessionStatus;
import kz.kenjo.domain.Tariff;
import kz.kenjo.domain.TariffType;
import kz.kenjo.domain.Workstation;
import kz.kenjo.domain.WorkstationStatus;
import kz.kenjo.domain.event.SessionEvents;
import kz.kenjo.repository.CustomerRepository;
import kz.kenjo.repository.GameSessionRepository;
import kz.kenjo.repository.TariffRepository;
import kz.kenjo.repository.WorkstationRepository;
import kz.kenjo.service.exception.ConflictException;
import kz.kenjo.service.exception.InsufficientFundsException;
import kz.kenjo.service.exception.NotFoundException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Жизненный цикл игровой сессии и её тарификация.
 *
 * <p>Деньги считаются только здесь и только на сервере. Агент на клиентском ПК
 * ничего не решает — он лишь сообщает о событиях и исполняет команды.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class SessionService {

  private final GameSessionRepository sessions;
  private final WorkstationRepository workstations;
  private final CustomerRepository customers;
  private final TariffRepository tariffs;
  private final AccountService accounts;
  private final ApplicationEventPublisher events;
  private final Clock clock;

  @Transactional
  public GameSession start(Long workstationId, Long customerId, Long tariffId) {
    Instant now = clock.instant();

    Workstation workstation =
        workstations
            .findById(workstationId)
            .orElseThrow(() -> new NotFoundException("workstation", workstationId));
    Customer customer =
        customers.findById(customerId).orElseThrow(() -> new NotFoundException("customer", customerId));
    Tariff tariff = tariffs.findById(tariffId).orElseThrow(() -> new NotFoundException("tariff", tariffId));

    if (workstation.getStatus() == WorkstationStatus.MAINTENANCE) {
      throw new ConflictException("workstation " + workstationId + " is under maintenance");
    }
    // Частичные уникальные индексы не дадут вставить вторую открытую сессию,
    // но понятную ошибку лучше вернуть до похода в БД.
    sessions
        .findOpenByWorkstation(workstationId)
        .ifPresent(
            open -> {
              throw new ConflictException(
                  "workstation " + workstationId + " already busy with session " + open.getId());
            });
    // Один аккаунт — одна машина. Пауза тоже считается занятостью: машина под ней
    // не освобождена, и вторую сессию с того же аккаунта начинать нельзя.
    sessions
        .findOpenByCustomer(customerId)
        .ifPresent(
            open -> {
              throw new ConflictException(
                  "customer "
                      + customerId
                      + " already has an open session on workstation "
                      + open.getWorkstation().getNumber());
            });

    if (!tariff.getClub().getId().equals(workstation.getClub().getId())) {
      throw new ConflictException("tariff " + tariffId + " belongs to another club");
    }
    if (tariff.getZone() != workstation.getZone()) {
      throw new ConflictException(
          "tariff zone " + tariff.getZone() + " does not match workstation zone " + workstation.getZone());
    }
    if (!tariff.isActiveAt(LocalTime.now(clock))) {
      throw new ConflictException("tariff " + tariffId + " is not active at this time of day");
    }

    GameSession session = new GameSession();
    session.setWorkstation(workstation);
    session.setCustomer(customer);
    session.setTariff(tariff);
    session.setStatus(SessionStatus.ACTIVE);
    session.setStartedAt(now);
    session.setChargedUntil(now);
    session.setBilledMinutes(0L);
    session.setChargedMinor(0L);
    // saveAndFlush, а не save: проверки выше не держат гонку — два одновременных
    // запроса оба увидят «свободно». Ловят только индексы, а без flush нарушение
    // всплыло бы уже за пределами метода и превратилось в 500 вместо 409.
    try {
      session = sessions.saveAndFlush(session);
    } catch (DataIntegrityViolationException e) {
      throw asConflict(e, workstationId, customerId);
    }

    if (tariff.getType() == TariffType.PACKAGE) {
      // Пакет берём вперёд целиком: не хватило денег — сессия не начинается.
      long price = tariff.getPackagePriceMinor();
      accounts.charge(customer, price, session, "package " + tariff.getName());
      session.setChargedMinor(price);
    } else if (customer.getBalanceMinor() <= 0) {
      throw new InsufficientFundsException(customer.getBalanceMinor(), 1L);
    }

    workstation.setStatus(WorkstationStatus.BUSY);
    log.info(
        "session {} started: ws={} customer={} tariff={}",
        session.getId(),
        workstationId,
        customerId,
        tariffId);
    events.publishEvent(new SessionEvents.Started(session.getId(), workstationId, customerId));
    return session;
  }

  /** Ручная остановка: досчитываем время до текущего момента и закрываем. */
  @Transactional
  public GameSession stop(Long sessionId) {
    GameSession session = load(sessionId);
    if (!session.isOpen()) {
      throw new ConflictException("session " + sessionId + " is already finished");
    }
    Instant now = clock.instant();
    if (session.getStatus() == SessionStatus.ACTIVE) {
      settle(session, now);
    }
    if (session.getStatus() != SessionStatus.FINISHED) {
      finish(session, now, "stopped manually");
    }
    return session;
  }

  @Transactional
  public GameSession pause(Long sessionId) {
    GameSession session = load(sessionId);
    if (session.getStatus() != SessionStatus.ACTIVE) {
      throw new ConflictException("session " + sessionId + " is not active");
    }
    Instant now = clock.instant();
    settle(session, now);
    if (session.getStatus() == SessionStatus.ACTIVE) {
      session.setStatus(SessionStatus.PAUSED);
      session.getWorkstation().setStatus(WorkstationStatus.LOCKED);
      events.publishEvent(
          new SessionEvents.Paused(session.getId(), session.getWorkstation().getId()));
    }
    return session;
  }

  @Transactional
  public GameSession resume(Long sessionId) {
    GameSession session = load(sessionId);
    if (session.getStatus() != SessionStatus.PAUSED) {
      throw new ConflictException("session " + sessionId + " is not paused");
    }
    // Пока сессия стояла на паузе, машину могли вывести из оборота.
    // Без этой проверки resume молча вернул бы её в BUSY, затерев обслуживание.
    if (session.getWorkstation().getStatus() == WorkstationStatus.MAINTENANCE) {
      throw new ConflictException(
          "workstation " + session.getWorkstation().getId() + " is under maintenance");
    }
    // Граница оплаченного времени переносится на now — простой не тарифицируется.
    session.setChargedUntil(clock.instant());
    session.setStatus(SessionStatus.ACTIVE);
    session.getWorkstation().setStatus(WorkstationStatus.BUSY);
    events.publishEvent(new SessionEvents.Resumed(session.getId(), session.getWorkstation().getId()));
    return session;
  }

  /** Точка входа для планировщика: своя транзакция на каждую сессию. */
  @Transactional
  public boolean settleById(Long sessionId, Instant now) {
    GameSession session = sessions.findById(sessionId).orElse(null);
    if (session == null || session.getStatus() != SessionStatus.ACTIVE) {
      return false;
    }
    return settle(session, now);
  }

  /**
   * Тарифицирует время, накопившееся с {@code chargedUntil} до {@code now}.
   *
   * <p>Граница двигается ровно на число списанных целых минут, а не на {@code now} —
   * остаток секунд переносится на следующий тик и не теряется. Стоимость каждый раз
   * пересчитывается от общего числа минут, поэтому округление вниз не накапливается.
   *
   * @return true, если сессия была закрыта в ходе тарификации
   */
  boolean settle(GameSession session, Instant now) {
    long minutes = Duration.between(session.getChargedUntil(), now).toMinutes();
    if (minutes <= 0) {
      return false;
    }
    Tariff tariff = session.getTariff();
    long billedMinutes = session.getBilledMinutes() + minutes;
    session.setBilledMinutes(billedMinutes);
    session.setChargedUntil(session.getChargedUntil().plus(minutes, ChronoUnit.MINUTES));

    if (tariff.getType() == TariffType.PACKAGE) {
      // Деньги уже взяты при старте — остаётся следить, не вышло ли время.
      if (billedMinutes >= tariff.getPackageMinutes()) {
        finish(session, now, "package exhausted");
        return true;
      }
      return false;
    }

    long due = tariff.costForMinutes(billedMinutes) - session.getChargedMinor();
    if (due <= 0) {
      return false;
    }
    long charged =
        accounts.chargeAtMost(session.getCustomer(), due, session, "session " + session.getId());
    session.setChargedMinor(session.getChargedMinor() + charged);

    if (charged < due) {
      // Баланс кончился посреди интервала. Недобор списывать некуда —
      // check-constraint не пустит баланс в минус, поэтому просто закрываем.
      log.info("session {} out of funds: due={} charged={}", session.getId(), due, charged);
      finish(session, now, "out of funds");
      return true;
    }
    return false;
  }

  private void finish(GameSession session, Instant now, String reason) {
    session.setStatus(SessionStatus.FINISHED);
    session.setEndedAt(now);
    session.getWorkstation().setStatus(WorkstationStatus.FREE);
    log.info("session {} finished: {}", session.getId(), reason);
    events.publishEvent(
        new SessionEvents.Finished(session.getId(), session.getWorkstation().getId(), reason));
  }

  private GameSession load(Long sessionId) {
    return sessions.findById(sessionId).orElseThrow(() -> new NotFoundException("session", sessionId));
  }

  /**
   * Разбирает, какой именно индекс сработал, чтобы отказ был осмысленным.
   * Наружу текст ошибки БД не отдаём — он раскрывает устройство схемы.
   */
  private static ConflictException asConflict(
      DataIntegrityViolationException e, Long workstationId, Long customerId) {
    String cause = String.valueOf(e.getMostSpecificCause().getMessage());
    if (cause.contains("uq_session_open_per_customer")) {
      return new ConflictException("customer " + customerId + " already has an open session");
    }
    if (cause.contains("uq_session_active_per_workstation")) {
      return new ConflictException("workstation " + workstationId + " is already busy");
    }
    log.warn("unexpected integrity violation while starting session", e);
    return new ConflictException("could not start session");
  }
}
