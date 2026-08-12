package kz.kenjo.web.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.time.LocalTime;
import kz.kenjo.domain.LoyaltyLevel;
import kz.kenjo.domain.TariffType;
import kz.kenjo.domain.Zone;

public final class Requests {

  private Requests() {}

  public record Login(@NotBlank String login, @NotBlank String password) {}

  public record CreateClub(@NotBlank String name, String address) {}

  public record CreateWorkstation(@NotNull Integer number, @NotNull Zone zone) {}

  public record SetMaintenance(@NotNull Boolean underMaintenance) {}

  public record CreateCustomer(
      @NotBlank @Size(max = 64) String login,
      @Size(max = 32) String phone,
      @NotBlank @Size(min = 6, max = 128) String password) {}

  public record Deposit(@Positive long amountMinor, @Size(max = 500) String comment) {}

  public record SetLoyalty(@NotNull LoyaltyLevel level) {}

  public record CreateTariff(
      @NotBlank @Size(max = 128) String name,
      @NotNull TariffType type,
      @NotNull Zone zone,
      Long priceMinorPerHour,
      Integer packageMinutes,
      Long packagePriceMinor,
      LocalTime activeFrom,
      LocalTime activeTo) {}

  public record StartSession(
      @NotNull Long workstationId, @NotNull Long customerId, @NotNull Long tariffId) {}

  public record CreateBooking(
      @NotNull Long workstationId,
      @NotNull Long customerId,
      @NotNull Instant startsAt,
      @NotNull Instant endsAt) {}
}
