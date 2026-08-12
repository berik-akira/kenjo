package kz.kenjo.service;

import java.security.SecureRandom;
import java.util.Base64;
import java.util.List;
import kz.kenjo.domain.Club;
import kz.kenjo.domain.Workstation;
import kz.kenjo.domain.WorkstationStatus;
import kz.kenjo.domain.Zone;
import kz.kenjo.repository.ClubRepository;
import kz.kenjo.repository.GameSessionRepository;
import kz.kenjo.repository.WorkstationRepository;
import kz.kenjo.service.exception.ConflictException;
import kz.kenjo.service.exception.NotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class WorkstationService {

  private static final SecureRandom RANDOM = new SecureRandom();

  private final WorkstationRepository workstations;
  private final ClubRepository clubs;
  private final GameSessionRepository sessions;

  @Transactional
  public Workstation create(Long clubId, Integer number, Zone zone) {
    Club club = clubs.findById(clubId).orElseThrow(() -> new NotFoundException("club", clubId));
    if (workstations.existsByClubIdAndNumber(clubId, number)) {
      throw new ConflictException("workstation " + number + " already exists in club " + clubId);
    }
    Workstation workstation = new Workstation();
    workstation.setClub(club);
    workstation.setNumber(number);
    workstation.setZone(zone);
    workstation.setStatus(WorkstationStatus.OFFLINE);
    workstation.setAgentToken(generateToken());
    return workstations.save(workstation);
  }

  /** Токен скомпрометирован или машина переустановлена — старый агент отключится. */
  @Transactional
  public Workstation rotateAgentToken(Long workstationId) {
    Workstation workstation = load(workstationId);
    workstation.setAgentToken(generateToken());
    return workstation;
  }

  @Transactional
  public Workstation setMaintenance(Long workstationId, boolean underMaintenance) {
    Workstation workstation = load(workstationId);
    // Проверяем именно наличие открытой сессии, а не статус машины: сессия на паузе
    // оставляет её в LOCKED, и по статусу такая машина выглядела бы свободной.
    if (underMaintenance) {
      sessions
          .findOpenByWorkstation(workstationId)
          .ifPresent(
              open -> {
                throw new ConflictException(
                    "cannot service workstation "
                        + workstationId
                        + ": session "
                        + open.getId()
                        + " is still open");
              });
    }
    workstation.setStatus(
        underMaintenance ? WorkstationStatus.MAINTENANCE : WorkstationStatus.OFFLINE);
    return workstation;
  }

  @Transactional(readOnly = true)
  public List<Workstation> list(Long clubId) {
    return workstations.findAllByClubIdOrderByNumberAsc(clubId);
  }

  @Transactional(readOnly = true)
  public Workstation get(Long workstationId) {
    return load(workstationId);
  }

  private Workstation load(Long workstationId) {
    return workstations
        .findById(workstationId)
        .orElseThrow(() -> new NotFoundException("workstation", workstationId));
  }

  /** 256 бит энтропии в url-safe виде — 43 символа, укладывается в varchar(64). */
  private static String generateToken() {
    byte[] bytes = new byte[32];
    RANDOM.nextBytes(bytes);
    return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
  }
}
