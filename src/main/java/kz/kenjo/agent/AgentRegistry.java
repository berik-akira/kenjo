package kz.kenjo.agent;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.IOException;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import kz.kenjo.agent.protocol.AgentCommand;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.handler.ConcurrentWebSocketSessionDecorator;

/** Живые подключения агентов: workstationId → сокет. */
@Component
@RequiredArgsConstructor
@Slf4j
public class AgentRegistry {

  private static final int SEND_TIME_LIMIT_MS = 5_000;
  private static final int SEND_BUFFER_LIMIT_BYTES = 64 * 1024;

  private final Map<Long, WebSocketSession> connections = new ConcurrentHashMap<>();
  private final ObjectMapper objectMapper;

  /**
   * WebSocketSession не потокобезопасна на запись, а слать в неё будут и планировщик,
   * и REST-поток. Декоратор сериализует отправку и рвёт соединение, если агент
   * перестал вычитывать данные, — иначе буфер растёт бесконечно.
   */
  public void register(Long workstationId, WebSocketSession session) {
    WebSocketSession guarded =
        new ConcurrentWebSocketSessionDecorator(session, SEND_TIME_LIMIT_MS, SEND_BUFFER_LIMIT_BYTES);
    WebSocketSession previous = connections.put(workstationId, guarded);
    if (previous != null) {
      // Второй агент на той же машине — старое подключение больше не актуально.
      closeQuietly(previous);
    }
  }

  public void unregister(Long workstationId, WebSocketSession session) {
    // remove(key, value) — чтобы не выбить более новое подключение при позднем закрытии старого.
    connections.entrySet().removeIf(e -> e.getKey().equals(workstationId) && wraps(e.getValue(), session));
  }

  public boolean isOnline(Long workstationId) {
    WebSocketSession session = connections.get(workstationId);
    return session != null && session.isOpen();
  }

  public boolean send(Long workstationId, AgentCommand command) {
    WebSocketSession session = connections.get(workstationId);
    if (session == null || !session.isOpen()) {
      log.debug("agent for workstation {} is offline, command {} dropped", workstationId, command.type());
      return false;
    }
    try {
      session.sendMessage(new TextMessage(objectMapper.writeValueAsBytes(command)));
      return true;
    } catch (IOException | IllegalStateException e) {
      log.warn("failed to send {} to workstation {}", command.type(), workstationId, e);
      closeQuietly(session);
      connections.remove(workstationId, session);
      return false;
    }
  }

  private static boolean wraps(WebSocketSession stored, WebSocketSession raw) {
    return stored == raw
        || (stored instanceof ConcurrentWebSocketSessionDecorator decorator
            && decorator.getDelegate() == raw);
  }

  private static void closeQuietly(WebSocketSession session) {
    try {
      session.close();
    } catch (IOException e) {
      log.debug("failed to close agent session", e);
    }
  }
}
