package kz.kenjo.web.dto;

import java.time.Instant;
import java.time.LocalTime;
import java.util.Map;
import kz.kenjo.domain.AccountTx;
import kz.kenjo.domain.Booking;
import kz.kenjo.domain.BookingStatus;
import kz.kenjo.domain.Club;
import kz.kenjo.domain.Customer;
import kz.kenjo.domain.GameSession;
import kz.kenjo.domain.LoyaltyLevel;
import kz.kenjo.domain.SessionStatus;
import kz.kenjo.domain.Tariff;
import kz.kenjo.domain.TariffType;
import kz.kenjo.domain.TxType;
import kz.kenjo.domain.Workstation;
import kz.kenjo.domain.WorkstationStatus;
import kz.kenjo.domain.Zone;

/**
 * Представления для API.
 *
 * <p>Собираются только внутри транзакции чтения: {@code open-in-view} выключен,
 * поэтому дотянуться до ленивой связи из контроллера уже нельзя.
 */
public final class Views {

  private Views() {}

  public record ClubView(Long id, String name, String address) {
    public static ClubView of(Club club) {
      return new ClubView(club.getId(), club.getName(), club.getAddress());
    }
  }

  public record WorkstationView(
      Long id, Integer number, Zone zone, WorkstationStatus status, boolean agentOnline) {
    public static WorkstationView of(Workstation ws, boolean agentOnline) {
      return new WorkstationView(ws.getId(), ws.getNumber(), ws.getZone(), ws.getStatus(), agentOnline);
    }
  }

  /** Токен агента отдаётся ровно один раз — при создании машины или ротации. */
  public record WorkstationCreatedView(Long id, Integer number, Zone zone, String agentToken) {
    public static WorkstationCreatedView of(Workstation ws) {
      return new WorkstationCreatedView(ws.getId(), ws.getNumber(), ws.getZone(), ws.getAgentToken());
    }
  }

  public record CustomerView(
      Long id, String login, String phone, long balanceMinor, LoyaltyLevel loyaltyLevel) {
    public static CustomerView of(Customer c) {
      return new CustomerView(
          c.getId(), c.getLogin(), c.getPhone(), c.getBalanceMinor(), c.getLoyaltyLevel());
    }
  }

  public record TariffView(
      Long id,
      String name,
      TariffType type,
      Zone zone,
      Long priceMinorPerHour,
      Integer packageMinutes,
      Long packagePriceMinor,
      LocalTime activeFrom,
      LocalTime activeTo,
      boolean active) {
    public static TariffView of(Tariff t) {
      return new TariffView(
          t.getId(),
          t.getName(),
          t.getType(),
          t.getZone(),
          t.getPriceMinorPerHour(),
          t.getPackageMinutes(),
          t.getPackagePriceMinor(),
          t.getActiveFrom(),
          t.getActiveTo(),
          t.isActive());
    }
  }

  public record SessionView(
      Long id,
      Long workstationId,
      Integer workstationNumber,
      Long customerId,
      String customerLogin,
      Long tariffId,
      String tariffName,
      SessionStatus status,
      Instant startedAt,
      Instant endedAt,
      long billedMinutes,
      long chargedMinor) {
    public static SessionView of(GameSession s) {
      return new SessionView(
          s.getId(),
          s.getWorkstation().getId(),
          s.getWorkstation().getNumber(),
          s.getCustomer().getId(),
          s.getCustomer().getLogin(),
          s.getTariff().getId(),
          s.getTariff().getName(),
          s.getStatus(),
          s.getStartedAt(),
          s.getEndedAt(),
          s.getBilledMinutes(),
          s.getChargedMinor());
    }
  }

  public record BookingView(
      Long id,
      Long workstationId,
      Integer workstationNumber,
      Long customerId,
      String customerLogin,
      Instant startsAt,
      Instant endsAt,
      BookingStatus status) {
    public static BookingView of(Booking b) {
      return new BookingView(
          b.getId(),
          b.getWorkstation().getId(),
          b.getWorkstation().getNumber(),
          b.getCustomer().getId(),
          b.getCustomer().getLogin(),
          b.getStartsAt(),
          b.getEndsAt(),
          b.getStatus());
    }
  }

  public record TxView(
      Long id, TxType type, long amountMinor, Long sessionId, String comment, Instant createdAt) {
    public static TxView of(AccountTx tx) {
      return new TxView(
          tx.getId(),
          tx.getType(),
          tx.getAmountMinor(),
          tx.getSession() == null ? null : tx.getSession().getId(),
          tx.getComment(),
          tx.getCreatedAt());
    }
  }

  public record TokenView(String token, Instant expiresAt, Long customerId, String login) {}

  public record RevenueView(Instant from, Instant to, long revenueMinor) {}

  public record OccupancyView(Map<WorkstationStatus, Long> counts, long total) {}

  public record ApiError(String error, String message) {}
}
