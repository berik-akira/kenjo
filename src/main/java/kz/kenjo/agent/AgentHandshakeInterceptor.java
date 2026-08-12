package kz.kenjo.agent;

import java.util.Map;
import java.util.Optional;
import kz.kenjo.domain.Workstation;
import kz.kenjo.repository.WorkstationRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.server.ServerHttpRequest;
import org.springframework.http.server.ServerHttpResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.WebSocketHandler;
import org.springframework.web.socket.server.HandshakeInterceptor;

/**
 * Пускает агента только с валидным токеном машины.
 *
 * <p>Токен читается из заголовка {@code Authorization}, а не из query-строки: URL
 * оседает в логах прокси и в истории, а это долгоживущий секрет. Агент — нативное
 * приложение, поставить заголовок ему ничто не мешает.
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class AgentHandshakeInterceptor implements HandshakeInterceptor {

  public static final String WORKSTATION_ID = "workstationId";

  private static final String BEARER = "Bearer ";

  private final WorkstationRepository workstations;

  @Override
  public boolean beforeHandshake(
      ServerHttpRequest request,
      ServerHttpResponse response,
      WebSocketHandler handler,
      Map<String, Object> attributes) {

    String token = bearerToken(request);
    if (token == null) {
      response.setStatusCode(HttpStatus.UNAUTHORIZED);
      return false;
    }
    Optional<Workstation> workstation = workstations.findByAgentToken(token);
    if (workstation.isEmpty()) {
      log.warn("agent handshake rejected: unknown token");
      response.setStatusCode(HttpStatus.UNAUTHORIZED);
      return false;
    }
    attributes.put(WORKSTATION_ID, workstation.get().getId());
    return true;
  }

  @Override
  public void afterHandshake(
      ServerHttpRequest request,
      ServerHttpResponse response,
      WebSocketHandler handler,
      Exception exception) {
    // Состояние машины выставляется уже после установки соединения, в хендлере.
  }

  private static String bearerToken(ServerHttpRequest request) {
    String header = request.getHeaders().getFirst(HttpHeaders.AUTHORIZATION);
    if (header == null || !header.startsWith(BEARER)) {
      return null;
    }
    String token = header.substring(BEARER.length()).trim();
    return token.isEmpty() ? null : token;
  }
}
