package kz.kenjo.repository;

import java.util.List;
import java.util.Optional;
import kz.kenjo.domain.Workstation;
import kz.kenjo.domain.WorkstationStatus;
import org.springframework.data.jpa.repository.JpaRepository;

public interface WorkstationRepository extends JpaRepository<Workstation, Long> {

  List<Workstation> findAllByClubIdOrderByNumberAsc(Long clubId);

  List<Workstation> findAllByClubIdAndStatus(Long clubId, WorkstationStatus status);

  Optional<Workstation> findByClubIdAndNumber(Long clubId, Integer number);

  /** Используется на хендшейке агента — токен уникален глобально. */
  Optional<Workstation> findByAgentToken(String agentToken);

  boolean existsByClubIdAndNumber(Long clubId, Integer number);
}
