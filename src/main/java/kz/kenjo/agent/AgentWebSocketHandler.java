package kz.kenjo.agent;

import com.fasterxml.jackson.databind.ObjectMapper;
import kz.kenjo.agent.protocol.AgentMessage;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.handler.TextWebSocketHandler;

@Component
@RequiredArgsConstructor
@Slf4j
public class AgentWebSocketHandler extends TextWebSocketHandler {

  private final AgentRegistry registry;
  private final AgentPresenceService presence;
  private final ObjectMapper objectMapper;

  @Override
  public void afterConnectionEstablished(WebSocketSession session) {
    Long workstationId = workstationId(session);
    if (workstationId == null) {
      return;
    }
    registry.register(workstationId, session);
    log.info("agent for workstation {} connected", workstationId);
    // Синхронизируем экран сразу: агент мог перезапуститься посреди сессии.
    registry.send(workstationId, presence.onConnect(workstationId));
  }

  @Override
  protected void handleTextMessage(WebSocketSession session, TextMessage message) throws Exception {
    Long workstationId = workstationId(session);
    if (workstationId == null) {
      return;
    }
    AgentMessage incoming;
    try {
      incoming = objectMapper.readValue(message.getPayload(), AgentMessage.class);
    } catch (Exception e) {
      log.warn("workstation {} sent unparseable message", workstationId);
      return;
    }
    if (incoming.type() == null) {
      return;
    }
    switch (incoming.type()) {
      case "HELLO" -> {
        log.info("workstation {} agent version {}", workstationId, incoming.version());
        registry.send(workstationId, presence.onConnect(workstationId));
      }
      case "HEARTBEAT" -> log.trace("heartbeat from workstation {}", workstationId);
      default -> log.debug("workstation {} sent unknown type {}", workstationId, incoming.type());
    }
  }

  @Override
  public void afterConnectionClosed(WebSocketSession session, CloseStatus status) {
    Long workstationId = workstationId(session);
    if (workstationId == null) {
      return;
    }
    registry.unregister(workstationId, session);
    presence.onDisconnect(workstationId);
  }

  @Override
  public void handleTransportError(WebSocketSession session, Throwable exception) {
    log.warn("agent transport error on workstation {}", workstationId(session), exception);
  }

  private static Long workstationId(WebSocketSession session) {
    Object value = session.getAttributes().get(AgentHandshakeInterceptor.WORKSTATION_ID);
    return value instanceof Long id ? id : null;
  }
}
