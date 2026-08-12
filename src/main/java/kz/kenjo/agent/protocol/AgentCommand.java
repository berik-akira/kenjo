package kz.kenjo.agent.protocol;

/**
 * Команда сервера агенту. Агент не принимает решений — он их исполняет.
 *
 * @param type UNLOCK — пустить за машину, LOCK — заблокировать экран, STATE — синхронизация
 * @param sessionId идентификатор сессии, если она есть
 * @param reason человекочитаемая причина блокировки, показывается на экране
 * @param remainingMinutes сколько минут оплачено вперёд, null для почасового тарифа
 */
public record AgentCommand(
    String type, Long sessionId, String reason, Long remainingMinutes) {

  public static AgentCommand unlock(Long sessionId, Long remainingMinutes) {
    return new AgentCommand("UNLOCK", sessionId, null, remainingMinutes);
  }

  public static AgentCommand lock(String reason) {
    return new AgentCommand("LOCK", null, reason, null);
  }

  public static AgentCommand state(Long sessionId, String reason) {
    return new AgentCommand("STATE", sessionId, reason, null);
  }
}
