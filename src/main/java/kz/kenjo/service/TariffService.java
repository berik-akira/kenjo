package kz.kenjo.service;

import java.time.LocalTime;
import java.util.List;
import kz.kenjo.domain.Club;
import kz.kenjo.domain.Tariff;
import kz.kenjo.domain.TariffType;
import kz.kenjo.domain.Zone;
import kz.kenjo.repository.ClubRepository;
import kz.kenjo.repository.TariffRepository;
import kz.kenjo.service.exception.ConflictException;
import kz.kenjo.service.exception.NotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class TariffService {

  private final TariffRepository tariffs;
  private final ClubRepository clubs;

  @Transactional
  public Tariff create(
      Long clubId,
      String name,
      TariffType type,
      Zone zone,
      Long priceMinorPerHour,
      Integer packageMinutes,
      Long packagePriceMinor,
      LocalTime activeFrom,
      LocalTime activeTo) {

    Club club = clubs.findById(clubId).orElseThrow(() -> new NotFoundException("club", clubId));
    // Те же правила, что и chk_tariff_shape в БД — но с внятным сообщением.
    if (type == TariffType.HOURLY && priceMinorPerHour == null) {
      throw new ConflictException("hourly tariff requires priceMinorPerHour");
    }
    if (type == TariffType.PACKAGE && (packageMinutes == null || packagePriceMinor == null)) {
      throw new ConflictException("package tariff requires packageMinutes and packagePriceMinor");
    }
    if ((activeFrom == null) != (activeTo == null)) {
      throw new ConflictException("activeFrom and activeTo must be set together");
    }

    Tariff tariff = new Tariff();
    tariff.setClub(club);
    tariff.setName(name);
    tariff.setType(type);
    tariff.setZone(zone);
    tariff.setPriceMinorPerHour(priceMinorPerHour);
    tariff.setPackageMinutes(packageMinutes);
    tariff.setPackagePriceMinor(packagePriceMinor);
    tariff.setActiveFrom(activeFrom);
    tariff.setActiveTo(activeTo);
    tariff.setActive(true);
    return tariffs.save(tariff);
  }

  @Transactional(readOnly = true)
  public List<Tariff> list(Long clubId) {
    return tariffs.findAllByClubIdAndActiveTrue(clubId);
  }

  @Transactional(readOnly = true)
  public List<Tariff> listForZone(Long clubId, Zone zone) {
    return tariffs.findAllByClubIdAndZoneAndActiveTrue(clubId, zone);
  }

  @Transactional
  public Tariff deactivate(Long tariffId) {
    Tariff tariff =
        tariffs.findById(tariffId).orElseThrow(() -> new NotFoundException("tariff", tariffId));
    // Идущие сессии не трогаем: тариф у них уже зафиксирован ссылкой.
    tariff.setActive(false);
    return tariff;
  }
}
