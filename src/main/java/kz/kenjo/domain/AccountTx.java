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
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;

/**
 * Журнал движения денег по счёту клиента: append-only. Строки не обновляются и не
 * удаляются — баланс клиента обязан сходиться с суммой этих записей.
 */
@Entity
@Table(name = "account_tx")
@Getter
@Setter
@NoArgsConstructor
public class AccountTx {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(name = "customer_id", nullable = false)
  private Customer customer;

  @Enumerated(EnumType.STRING)
  @Column(name = "type", nullable = false, length = 32)
  private TxType type;

  /** Знаковая сумма в тиын: пополнение положительное, списание отрицательное. */
  @Column(name = "amount_minor", nullable = false)
  private long amountMinor;

  /** Заполнено только у списаний за игровое время. */
  @ManyToOne(fetch = FetchType.LAZY)
  @JoinColumn(name = "session_id")
  private GameSession session;

  @Column(name = "comment", length = 500)
  private String comment;

  @CreationTimestamp
  @Column(name = "created_at", nullable = false, updatable = false)
  private Instant createdAt;
}
