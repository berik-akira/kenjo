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
import org.hibernate.annotations.CreationTimestamp;

@Entity
@Table(name = "customer")
@Getter
@Setter
@NoArgsConstructor
public class Customer {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(name = "club_id", nullable = false)
  private Club club;

  @Column(name = "login", nullable = false, length = 64)
  private String login;

  @Column(name = "phone", length = 32)
  private String phone;

  @Column(name = "password_hash", nullable = false)
  private String passwordHash;

  /** Баланс в тиын. В минус уходить нельзя — это же гарантирует check-constraint. */
  @Column(name = "balance_minor", nullable = false)
  private long balanceMinor;

  @Enumerated(EnumType.STRING)
  @Column(name = "loyalty_level", nullable = false, length = 32)
  private LoyaltyLevel loyaltyLevel = LoyaltyLevel.BASE;

  /**
   * Баланс правят и биллинг-планировщик, и админ вручную. Без оптимистичной блокировки эти двое
   * затирают друг друга.
   */
  @Version
  @Column(name = "version", nullable = false)
  private long version;

  @CreationTimestamp
  @Column(name = "created_at", nullable = false, updatable = false)
  private Instant createdAt;
}
