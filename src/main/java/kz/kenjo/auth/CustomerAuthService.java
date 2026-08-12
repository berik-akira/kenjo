package kz.kenjo.auth;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import kz.kenjo.domain.Customer;
import kz.kenjo.repository.CustomerRepository;
import kz.kenjo.service.exception.AuthenticationFailedException;
import kz.kenjo.web.dto.Views;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CustomerAuthService {

  public static final String ROLE_CUSTOMER = "CUSTOMER";
  private static final String ISSUER = "kenjo";

  private final CustomerRepository customers;
  private final PasswordEncoder passwordEncoder;
  private final JwtEncoder jwtEncoder;
  private final Clock clock;
  private final Duration tokenTtl;

  /**
   * Хеш заведомо недостижимого пароля. Нужен, чтобы неверный логин обрабатывался
   * столько же времени, сколько верный: иначе разница в задержке выдаёт, какие
   * логины существуют.
   */
  private final String dummyHash;

  public CustomerAuthService(
      CustomerRepository customers,
      PasswordEncoder passwordEncoder,
      JwtEncoder jwtEncoder,
      Clock clock,
      @Value("${kenjo.auth.token-ttl}") Duration tokenTtl) {
    this.customers = customers;
    this.passwordEncoder = passwordEncoder;
    this.jwtEncoder = jwtEncoder;
    this.clock = clock;
    this.tokenTtl = tokenTtl;
    this.dummyHash = passwordEncoder.encode(java.util.UUID.randomUUID().toString());
  }

  @Transactional(readOnly = true)
  public Views.TokenView login(String login, String rawPassword) {
    Optional<Customer> found = customers.findByLogin(login);

    // matches() вызывается в обеих ветках намеренно — см. dummyHash.
    String hash = found.map(Customer::getPasswordHash).orElse(dummyHash);
    boolean matches = passwordEncoder.matches(rawPassword, hash);

    if (found.isEmpty() || !matches) {
      throw new AuthenticationFailedException();
    }
    return issueToken(found.get());
  }

  private Views.TokenView issueToken(Customer customer) {
    Instant now = clock.instant();
    Instant expiresAt = now.plus(tokenTtl);

    JwtClaimsSet claims =
        JwtClaimsSet.builder()
            .issuer(ISSUER)
            .issuedAt(now)
            .expiresAt(expiresAt)
            .subject(String.valueOf(customer.getId()))
            .claim("login", customer.getLogin())
            .claim("clubId", customer.getClub().getId())
            .claim("roles", List.of(ROLE_CUSTOMER))
            .build();

    // Алгоритм задаём явно: по умолчанию энкодер выбрал бы RS256 и упал на HMAC-ключе.
    JwsHeader header = JwsHeader.with(MacAlgorithm.HS256).build();
    String token = jwtEncoder.encode(JwtEncoderParameters.from(header, claims)).getTokenValue();

    return new Views.TokenView(token, expiresAt, customer.getId(), customer.getLogin());
  }
}
