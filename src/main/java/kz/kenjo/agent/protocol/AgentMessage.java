package kz.kenjo.agent.protocol;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/**
 * Сообщение от агента серверу.
 *
 * @param type HELLO при подключении, HEARTBEAT периодически
 * @param version версия агента — пригодится, когда протокол разойдётся между сборками
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record AgentMessage(String type, String version) {}
