package kz.kenjo.web;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import kz.kenjo.agent.AgentRegistry;
import kz.kenjo.domain.Customer;
import kz.kenjo.domain.WorkstationStatus;
import kz.kenjo.repository.AccountTxRepository;
import kz.kenjo.repository.BookingRepository;
import kz.kenjo.repository.CustomerRepository;
import kz.kenjo.repository.GameSessionRepository;
import kz.kenjo.repository.TariffRepository;
import kz.kenjo.repository.WorkstationRepository;
import kz.kenjo.service.ReportService;
import kz.kenjo.service.exception.NotFoundException;
import kz.kenjo.web.dto.Views;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Чтения для API: тянут связи и тут же сворачивают их в DTO.
 *
 * <p>Существует отдельно от доменных сервисов по одной причине: {@code open-in-view}
 * выключен, значит после выхода из транзакции ленивые связи недоступны. Собирать
 * представление надо там же, где открыт persistence context.
 */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ViewQueries {

  private final WorkstationRepository workstations;
  private final CustomerRepository customers;
  private final TariffRepository tariffs;
  private final GameSessionRepository sessions;
  private final BookingRepository bookings;
  private final AccountTxRepository transactions;
  private final ReportService reports;
  private final AgentRegistry agents;

  public List<Views.WorkstationView> workstations(Long clubId) {
    return workstations.findAllByClubIdOrderByNumberAsc(clubId).stream()
        .map(ws -> Views.WorkstationView.of(ws, agents.isOnline(ws.getId())))
        .toList();
  }

  public Views.WorkstationView workstation(Long workstationId) {
    return workstations
        .findById(workstationId)
        .map(ws -> Views.WorkstationView.of(ws, agents.isOnline(ws.getId())))
        .orElseThrow(() -> new NotFoundException("workstation", workstationId));
  }

  public List<Views.CustomerView> customers(Long clubId, String search) {
    List<Customer> found =
        (search == null || search.isBlank())
            ? customers.findAllByClubIdOrderByLoginAsc(clubId)
            : customers.findTop50ByClubIdAndLoginStartingWithIgnoreCaseOrderByLoginAsc(
                clubId, search.trim());
    return found.stream().map(Views.CustomerView::of).toList();
  }

  public Views.CustomerView customer(Long customerId) {
    return customers
        .findById(customerId)
        .map(Views.CustomerView::of)
        .orElseThrow(() -> new NotFoundException("customer", customerId));
  }

  public List<Views.TariffView> tariffs(Long clubId) {
    return tariffs.findAllByClubIdAndActiveTrue(clubId).stream().map(Views.TariffView::of).toList();
  }

  public Views.SessionView session(Long sessionId) {
    return sessions
        .findByIdWithDetails(sessionId)
        .map(Views.SessionView::of)
        .orElseThrow(() -> new NotFoundException("session", sessionId));
  }

  public List<Views.SessionView> openSessions() {
    return reports.openSessions().stream().map(Views.SessionView::of).toList();
  }

  public List<Views.SessionView> customerSessions(Long customerId) {
    return sessions.findHistoryByCustomer(customerId).stream().map(Views.SessionView::of).toList();
  }

  public Views.BookingView booking(Long bookingId) {
    return bookings
        .findByIdWithDetails(bookingId)
        .map(Views.BookingView::of)
        .orElseThrow(() -> new NotFoundException("booking", bookingId));
  }

  public List<Views.BookingView> customerBookings(Long customerId) {
    return bookings.findByCustomerWithDetails(customerId).stream().map(Views.BookingView::of).toList();
  }

  public List<Views.BookingView> bookingsBetween(Instant from, Instant to) {
    return bookings.findActiveOverlapping(from, to).stream().map(Views.BookingView::of).toList();
  }

  public Page<Views.TxView> transactions(Long customerId, Pageable pageable) {
    return transactions
        .findAllByCustomerIdOrderByCreatedAtDesc(customerId, pageable)
        .map(Views.TxView::of);
  }

  public Views.RevenueView revenue(Long clubId, Instant from, Instant to) {
    return new Views.RevenueView(from, to, reports.revenue(clubId, from, to));
  }

  public Views.OccupancyView occupancy(Long clubId) {
    Map<WorkstationStatus, Long> counts = reports.occupancy(clubId);
    long total = counts.values().stream().mapToLong(Long::longValue).sum();
    return new Views.OccupancyView(counts, total);
  }
}
