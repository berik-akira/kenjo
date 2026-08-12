package kz.kenjo.config;

import kz.kenjo.agent.AgentHandshakeInterceptor;
import kz.kenjo.agent.AgentWebSocketHandler;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.socket.config.annotation.EnableWebSocket;
import org.springframework.web.socket.config.annotation.WebSocketConfigurer;
import org.springframework.web.socket.config.annotation.WebSocketHandlerRegistry;

@Configuration
@EnableWebSocket
@RequiredArgsConstructor
public class WebSocketConfig implements WebSocketConfigurer {

  private final AgentWebSocketHandler agentHandler;
  private final AgentHandshakeInterceptor agentHandshakeInterceptor;

  @Override
  public void registerWebSocketHandlers(WebSocketHandlerRegistry registry) {
    // Origins намеренно не расширяем: агент — нативное приложение и заголовок Origin
    // не шлёт, а разрешить «любой» означало бы пустить сюда и веб-страницы.
    registry.addHandler(agentHandler, "/ws/agent").addInterceptors(agentHandshakeInterceptor);
  }
}
