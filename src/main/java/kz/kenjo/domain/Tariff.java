package kz.kenjo.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.time.Instant;
import java.time.LocalTime;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;

@Entity
@Table(name = "tariff")
@Getter
@Setter
@NoArgsConstructor
public class Tariff {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(name = "club_id", nullable = false)
  private Club club;

  @Column(name = "name", nullable = false, length = 128)
  private String name;

  @Enumerated(EnumType.STRING)
  @Column(name = "type", nullable = false, length = 32)
  private TariffType type;

  @Enumerated(EnumType.STRING)
  @Column(name = "zone", nullable = false, length = 32)
  private Zone zone;

  /** Цена часа в тиын. Заполнена только у HOURLY. */
  @Column(name = "price_minor_per_hour")
  private Long priceMinorPerHour;

  /** Длительность пакета. Заполнена только у PACKAGE. */
  @Column(name = "package_minutes")
  private Integer packageMinutes;

  /** Цена пакета в тиын. Заполнена только у PACKAGE. */
  @Column(name = "package_price_minor")
  private Long packagePriceMinor;

  /** Окно действия тарифа в течение суток (например, ночной). null — круглосуточно. */
  @Column(name = "active_from")
  private LocalTime activeFrom;

  @Column(name = "active_to")
  private LocalTime activeTo;

  @Column(name = "active", nullable = false)
  private boolean active = true;

  @CreationTimestamp
  @Column(name = "created_at", nullable = false, updatable = false)
  private Instant createdAt;

  /**
   * Стоимость {@code minutes} минут игры, тиын.
   *
   * <p>Считается всегда от начала сессии, а не приращениями за тик. Иначе округление
   * вниз на каждом тике накапливается: при 500 тг/час поминутное деление теряет
   * ~20 тиын в час, и чем чаще тик, тем больше расхождение. Здесь же округление
   * применяется один раз к полному интервалу.
   *
   * <p>Для пакета время не влияет на цену — она фиксирована и берётся вперёд.
   */
  public long costForMinutes(long minutes) {
    if (minutes < 0) {
      throw new IllegalArgumentException("minutes must not be negative: " + minutes);
    }
    return switch (type) {
      case HOURLY -> Math.floorDiv(priceMinorPerHour * minutes, 60L);
      case PACKAGE -> packagePriceMinor;
    };
  }

  /** Действует ли тариф в указанный момент суток. null-границы означают круглосуточно. */
  public boolean isActiveAt(LocalTime time) {
    if (!active) {
      return false;
    }
    if (activeFrom == null || activeTo == null) {
      return true;
    }
    // Ночной тариф (22:00–08:00) пересекает полночь, поэтому интервал перевёрнут.
    return activeFrom.isAfter(activeTo)
        ? !time.isBefore(activeFrom) || time.isBefore(activeTo)
        : !time.isBefore(activeFrom) && time.isBefore(activeTo);
  }
}
