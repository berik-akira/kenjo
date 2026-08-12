package kz.kenjo.repository;

import java.util.List;
import kz.kenjo.domain.Tariff;
import kz.kenjo.domain.Zone;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TariffRepository extends JpaRepository<Tariff, Long> {

  List<Tariff> findAllByClubIdAndActiveTrue(Long clubId);

  List<Tariff> findAllByClubIdAndZoneAndActiveTrue(Long clubId, Zone zone);
}
