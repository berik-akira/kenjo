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
import jakarta.persistence.Version;
import java.time.Instant;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "game_session")
@Getter
@Setter
@NoArgsConstructor
public class GameSession {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(name = "workstation_id", nullable = false)
  private Workstation workstation;

  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(name = "customer_id", nullable = false)
  private Customer customer;

  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(name = "tariff_id", nullable = false)
  private Tariff tariff;

  @Enumerated(EnumType.STRING)
  @Column(name = "status", nullable = false, length = 32)
  private SessionStatus status = SessionStatus.ACTIVE;

  @Column(name = "started_at", nullable = false, updatable = false)
  private Instant startedAt;

  /**
   * Граница оплаченного времени. Планировщик списывает только промежуток
   * [chargedUntil, now) и двигает границу вперёд — поэтому повторный тик
   * или перезапуск приложения не приводят к двойному списанию.
   */
  @Column(name = "charged_until", nullable = false)
  private Instant chargedUntil;

  @Column(name = "ended_at")
  private Instant endedAt;

  /**
   * Суммарно затарифицированные минуты. Нельзя вывести из (now - startedAt):
   * пауза останавливает начисление, а startedAt продолжает идти.
   */
  @Column(name = "billed_minutes", nullable = false)
  private long billedMinutes;

  /** Сколько всего списано по этой сессии, тиын. */
  @Column(name = "charged_minor", nullable = false)
  private long chargedMinor;

  @Version
  @Column(name = "version", nullable = false)
  private long version;

  public boolean isOpen() {
    return status == SessionStatus.ACTIVE || status == SessionStatus.PAUSED;
  }
}
