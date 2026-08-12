package kz.kenjo.scheduler;

import kz.kenjo.service.BookingService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@Slf4j
public class BookingScheduler {

  private final BookingService bookingService;

  /** Просроченные брони держат exclude-констрейнт и мешают бронировать заново. */
  @Scheduled(fixedDelayString = "${kenjo.booking.expiry-scan}")
  public void expireStaleBookings() {
    try {
      bookingService.expireStale();
    } catch (RuntimeException e) {
      log.error("booking expiry scan failed", e);
    }
  }
}
