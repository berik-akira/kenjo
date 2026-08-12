package kz.kenjo.config;

import java.time.Clock;
import java.time.ZoneId;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class ClockConfig {

  /**
   * Время — зависимость, а не статический вызов: иначе биллинг тестируется только ожиданием.
   *
   * <p>Часовой пояс — местный для клуба, а не UTC: от него зависят окна действия
   * тарифов («ночной с 22:00»). Моменты времени при этом остаются абсолютными,
   * в БД всё лежит в timestamptz.
   */
  @Bean
  public Clock clock(@Value("${kenjo.club-zone}") String clubZone) {
    return Clock.system(ZoneId.of(clubZone));
  }
}
