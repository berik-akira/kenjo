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

@Entity
@Table(name = "workstation")
@Getter
@Setter
@NoArgsConstructor
public class Workstation {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(name = "club_id", nullable = false)
  private Club club;

  /** Номер машины в зале, уникален в пределах клуба. */
  @Column(name = "number", nullable = false)
  private Integer number;

  @Enumerated(EnumType.STRING)
  @Column(name = "zone", nullable = false, length = 32)
  private Zone zone;

  @Enumerated(EnumType.STRING)
  @Column(name = "status", nullable = false, length = 32)
  private WorkstationStatus status = WorkstationStatus.OFFLINE;

  /** Секрет агента. Наружу через API не отдаётся — только при создании машины. */
  @Column(name = "agent_token", nullable = false, length = 64)
  private String agentToken;

  @CreationTimestamp
  @Column(name = "created_at", nullable = false, updatable = false)
  private Instant createdAt;
}
