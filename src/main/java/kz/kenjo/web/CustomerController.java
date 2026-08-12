package kz.kenjo.web;

import jakarta.validation.Valid;
import java.util.List;
import kz.kenjo.service.AccountService;
import kz.kenjo.service.CustomerService;
import kz.kenjo.web.dto.Requests;
import kz.kenjo.web.dto.Views;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
public class CustomerController {

  private final CustomerService customers;
  private final AccountService accounts;
  private final ViewQueries views;

  /** Регистрирует администратор за стойкой — самостоятельной регистрации пока нет. */
  @PostMapping("/api/clubs/{clubId}/customers")
  @ResponseStatus(HttpStatus.CREATED)
  @PreAuthorize("hasRole('ADMIN')")
  public Views.CustomerView create(
      @PathVariable Long clubId, @Valid @RequestBody Requests.CreateCustomer request) {
    return Views.CustomerView.of(
        customers.create(clubId, request.login(), request.phone(), request.password()));
  }

  /** Список и поиск по клубу — нужен администратору за стойкой. */
  @GetMapping("/api/clubs/{clubId}/customers")
  @PreAuthorize("hasRole('ADMIN')")
  public List<Views.CustomerView> list(
      @PathVariable Long clubId, @RequestParam(required = false) String search) {
    return views.customers(clubId, search);
  }

  @GetMapping("/api/customers/{customerId}")
  @PreAuthorize("@accessGuard.isSelf(authentication, #customerId)")
  public Views.CustomerView get(@PathVariable Long customerId) {
    return views.customer(customerId);
  }

  /** Деньги вносит кассир. Клиент себе баланс не пополняет. */
  @PostMapping("/api/customers/{customerId}/deposit")
  @PreAuthorize("hasRole('ADMIN')")
  public Views.CustomerView deposit(
      @PathVariable Long customerId, @Valid @RequestBody Requests.Deposit request) {
    accounts.deposit(customerId, request.amountMinor(), request.comment());
    return views.customer(customerId);
  }

  @PostMapping("/api/customers/{customerId}/loyalty")
  @PreAuthorize("hasRole('ADMIN')")
  public Views.CustomerView setLoyalty(
      @PathVariable Long customerId, @Valid @RequestBody Requests.SetLoyalty request) {
    return Views.CustomerView.of(customers.setLoyaltyLevel(customerId, request.level()));
  }

  @GetMapping("/api/customers/{customerId}/transactions")
  @PreAuthorize("@accessGuard.isSelf(authentication, #customerId)")
  public Page<Views.TxView> transactions(
      @PathVariable Long customerId, @PageableDefault(size = 50) Pageable pageable) {
    return views.transactions(customerId, pageable);
  }

  @GetMapping("/api/customers/{customerId}/sessions")
  @PreAuthorize("@accessGuard.isSelf(authentication, #customerId)")
  public List<Views.SessionView> sessions(@PathVariable Long customerId) {
    return views.customerSessions(customerId);
  }

  @GetMapping("/api/customers/{customerId}/bookings")
  @PreAuthorize("@accessGuard.isSelf(authentication, #customerId)")
  public List<Views.BookingView> bookings(@PathVariable Long customerId) {
    return views.customerBookings(customerId);
  }
}
