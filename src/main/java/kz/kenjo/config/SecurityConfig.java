package kz.kenjo.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.provisioning.InMemoryUserDetailsManager;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.HttpStatusEntryPoint;

/**
 * Два способа входа в одну цепочку.
 *
 * <p>Персонал клуба — HTTP Basic с ролью ADMIN. Клиенты — Bearer-токен с ролью
 * CUSTOMER, выданный {@code /api/auth/login}. Фильтры Basic и Bearer уживаются:
 * срабатывает тот, чей заголовок пришёл.
 *
 * <p>Роль клиента сама по себе почти ничего не открывает — доступ к конкретным
 * данным решает {@code AccessGuard} через {@code @PreAuthorize} на методах.
 */
@Configuration
@EnableWebSecurity
@EnableMethodSecurity
public class SecurityConfig {

  @Bean
  public PasswordEncoder passwordEncoder() {
    return new BCryptPasswordEncoder();
  }

  @Bean
  public SecurityFilterChain filterChain(
      HttpSecurity http, JwtAuthenticationConverter jwtAuthenticationConverter) throws Exception {
    http
        // Ни сессий, ни cookie: подделать запрос браузеру нечем, CSRF-вектора нет.
        .csrf(csrf -> csrf.disable())
        .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
        .authorizeHttpRequests(
            auth ->
                auth
                    // Агент авторизуется токеном машины на хендшейке
                    // (AgentHandshakeInterceptor) — обычная аутентификация тут неприменима.
                    .requestMatchers("/ws/agent")
                    .permitAll()
                    .requestMatchers(HttpMethod.POST, "/api/auth/login")
                    .permitAll()
                    // Всё остальное — только аутентифицированным; кто именно что может,
                    // решают @PreAuthorize на методах контроллеров.
                    .requestMatchers("/api/**")
                    .authenticated()
                    .anyRequest()
                    .denyAll())
        .httpBasic(Customizer.withDefaults())
        .oauth2ResourceServer(
            oauth2 -> oauth2.jwt(jwt -> jwt.jwtAuthenticationConverter(jwtAuthenticationConverter)))
        // Без browser-popup: клиенту API нужен честный 401, а не диалог браузера.
        .exceptionHandling(
            e -> e.authenticationEntryPoint(new HttpStatusEntryPoint(HttpStatus.UNAUTHORIZED)));
    return http.build();
  }

  @Bean
  public UserDetailsService userDetailsService(
      @Value("${kenjo.admin.username}") String username,
      @Value("${kenjo.admin.password}") String password,
      PasswordEncoder passwordEncoder) {
    return new InMemoryUserDetailsManager(
        User.withUsername(username).password(passwordEncoder.encode(password)).roles("ADMIN").build());
  }
}
