package kz.kenjo.web;

import jakarta.validation.Valid;
import java.time.Instant;
import java.util.List;
import kz.kenjo.domain.Booking;
import kz.kenjo.service.BookingService;
import kz.kenjo.web.dto.Requests;
import kz.kenjo.web.dto.Views;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/bookings")
@RequiredArgsConstructor
public class BookingController {

  private final BookingService bookings;
  private final ViewQueries views;

  @PostMapping
  @ResponseStatus(HttpStatus.CREATED)
  @PreAuthorize("@accessGuard.isSelf(authentication, #request.customerId())")
  public Views.BookingView create(@Valid @RequestBody Requests.CreateBooking request) {
    Booking booking =
        bookings.create(
            request.workstationId(), request.customerId(), request.startsAt(), request.endsAt());
    return views.booking(booking.getId());
  }

  @PostMapping("/{bookingId}/cancel")
  @PreAuthorize("@accessGuard.ownsBooking(authentication, #bookingId)")
  public Views.BookingView cancel(@PathVariable Long bookingId) {
    bookings.cancel(bookingId);
    return views.booking(bookingId);
  }

  /** Отмечает администратор, когда клиент садится за машину. */
  @PostMapping("/{bookingId}/fulfill")
  @PreAuthorize("hasRole('ADMIN')")
  public Views.BookingView fulfill(@PathVariable Long bookingId) {
    bookings.fulfill(bookingId);
    return views.booking(bookingId);
  }

  @GetMapping("/{bookingId}")
  @PreAuthorize("@accessGuard.ownsBooking(authentication, #bookingId)")
  public Views.BookingView get(@PathVariable Long bookingId) {
    return views.booking(bookingId);
  }

  /** Сетка броней по всему залу — только персоналу. */
  @GetMapping
  @PreAuthorize("hasRole('ADMIN')")
  public List<Views.BookingView> between(
      @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant from,
      @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant to) {
    return views.bookingsBetween(from, to);
  }
}
