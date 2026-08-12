package kz.kenjo.auth;

import kz.kenjo.repository.BookingRepository;
import kz.kenjo.repository.GameSessionRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Проверки владения для {@code @PreAuthorize}.
 *
 * <p>Роль сама по себе ничего не решает: клиент с ролью CUSTOMER имеет доступ
 * только к собственным данным, и именно это здесь проверяется. Админ проходит везде.
 */
@Component("accessGuard")
@RequiredArgsConstructor
public class AccessGuard {

  private static final String ROLE_ADMIN = "ROLE_ADMIN";

  private final GameSessionRepository sessions;
  private final BookingRepository bookings;

  public boolean isSelf(Authentication authentication, Long customerId) {
    if (isAdmin(authentication)) {
      return true;
    }
    Long current = currentCustomerId(authentication);
    return current != null && current.equals(customerId);
  }

  @Transactional(readOnly = true)
  public boolean ownsSession(Authentication authentication, Long sessionId) {
    if (isAdmin(authentication)) {
      return true;
    }
    return sessions.findOwnerId(sessionId).map(id -> id.equals(currentCustomerId(authentication)))
        .orElse(false);
  }

  @Transactional(readOnly = true)
  public boolean ownsBooking(Authentication authentication, Long bookingId) {
    if (isAdmin(authentication)) {
      return true;
    }
    return bookings.findOwnerId(bookingId).map(id -> id.equals(currentCustomerId(authentication)))
        .orElse(false);
  }

  private static boolean isAdmin(Authentication authentication) {
    return authentication != null
        && authentication.getAuthorities().stream()
            .map(GrantedAuthority::getAuthority)
            .anyMatch(ROLE_ADMIN::equals);
  }

  /** subject токена — идентификатор клиента. У админа по Basic его нет. */
  private static Long currentCustomerId(Authentication authentication) {
    if (authentication == null || authentication.getName() == null) {
      return null;
    }
    try {
      return Long.valueOf(authentication.getName());
    } catch (NumberFormatException e) {
      return null;
    }
  }
}
