package kz.kenjo.service;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import kz.kenjo.domain.Booking;
import kz.kenjo.domain.BookingStatus;
import kz.kenjo.domain.Customer;
import kz.kenjo.domain.Workstation;
import kz.kenjo.domain.WorkstationStatus;
import kz.kenjo.repository.BookingRepository;
import kz.kenjo.repository.CustomerRepository;
import kz.kenjo.repository.WorkstationRepository;
import kz.kenjo.service.exception.ConflictException;
import kz.kenjo.service.exception.NotFoundException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Slf4j
public class BookingService {

  /** Защита от брони на год вперёд и от нулевых интервалов. */
  private static final Duration MIN_DURATION = Duration.ofMinutes(30);
  private static final Duration MAX_DURATION = Duration.ofHours(12);
  private static final Duration MAX_LEAD_TIME = Duration.ofDays(14);

  private final BookingRepository bookings;
  private final WorkstationRepository workstations;
  private final CustomerRepository customers;
  private final Clock clock;

  @Transactional
  public Booking create(Long workstationId, Long customerId, Instant startsAt, Instant endsAt) {
    Instant now = clock.instant();
    validateWindow(now, startsAt, endsAt);

    Workstation workstation =
        workstations
            .findById(workstationId)
            .orElseThrow(() -> new NotFoundException("workstation", workstationId));
    Customer customer =
        customers.findById(customerId).orElseThrow(() -> new NotFoundException("customer", customerId));

    if (workstation.getStatus() == WorkstationStatus.MAINTENANCE) {
      throw new ConflictException("workstation " + workstationId + " is under maintenance");
    }

    Booking booking = new Booking();
    booking.setWorkstation(workstation);
    booking.setCustomer(customer);
    booking.setStartsAt(startsAt);
    booking.setEndsAt(endsAt);
    booking.setStatus(BookingStatus.ACTIVE);

    try {
      // saveAndFlush, а не save: exclude-констрейнт сработает только на реальной
      // вставке, и без flush исключение прилетело бы уже за пределами метода.
      return bookings.saveAndFlush(booking);
    } catch (DataIntegrityViolationException e) {
      // Единственный источник правды о пересечениях — БД. Предварительная проверка
      // «свободно ли» здесь бесполезна: два параллельных запроса оба увидят свободно.
      throw new ConflictException(
          "workstation " + workstationId + " is already booked for this interval");
    }
  }

  @Transactional
  public Booking cancel(Long bookingId) {
    Booking booking =
        bookings.findById(bookingId).orElseThrow(() -> new NotFoundException("booking", bookingId));
    if (booking.getStatus() != BookingStatus.ACTIVE) {
      throw new ConflictException("booking " + bookingId + " is not active");
    }
    booking.setStatus(BookingStatus.CANCELLED);
    return booking;
  }

  @Transactional
  public Booking fulfill(Long bookingId) {
    Booking booking =
        bookings.findById(bookingId).orElseThrow(() -> new NotFoundException("booking", bookingId));
    if (booking.getStatus() != BookingStatus.ACTIVE) {
      throw new ConflictException("booking " + bookingId + " is not active");
    }
    booking.setStatus(BookingStatus.FULFILLED);
    return booking;
  }

  @Transactional(readOnly = true)
  public List<Booking> findOverlapping(Instant from, Instant to) {
    return bookings.findActiveOverlapping(from, to);
  }

  /** Клиент не пришёл — освобождаем окно, чтобы оно не блокировало новые брони. */
  @Transactional
  public int expireStale() {
    List<Booking> stale =
        bookings.findAllByStatusAndEndsAtBefore(BookingStatus.ACTIVE, clock.instant());
    stale.forEach(b -> b.setStatus(BookingStatus.EXPIRED));
    if (!stale.isEmpty()) {
      log.info("expired {} stale bookings", stale.size());
    }
    return stale.size();
  }

  private void validateWindow(Instant now, Instant startsAt, Instant endsAt) {
    if (!endsAt.isAfter(startsAt)) {
      throw new ConflictException("booking must end after it starts");
    }
    if (startsAt.isBefore(now)) {
      throw new ConflictException("booking cannot start in the past");
    }
    Duration duration = Duration.between(startsAt, endsAt);
    if (duration.compareTo(MIN_DURATION) < 0) {
      throw new ConflictException("booking is shorter than " + MIN_DURATION.toMinutes() + " minutes");
    }
    if (duration.compareTo(MAX_DURATION) > 0) {
      throw new ConflictException("booking is longer than " + MAX_DURATION.toHours() + " hours");
    }
    if (startsAt.isAfter(now.plus(MAX_LEAD_TIME))) {
      throw new ConflictException("booking is more than " + MAX_LEAD_TIME.toDays() + " days ahead");
    }
  }
}
