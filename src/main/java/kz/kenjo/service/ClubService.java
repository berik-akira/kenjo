package kz.kenjo.service;

import kz.kenjo.domain.Club;
import kz.kenjo.repository.ClubRepository;
import kz.kenjo.service.exception.NotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class ClubService {

  private final ClubRepository clubs;

  @Transactional
  public Club create(String name, String address) {
    Club club = new Club();
    club.setName(name);
    club.setAddress(address);
    return clubs.save(club);
  }

  @Transactional(readOnly = true)
  public Club get(Long clubId) {
    return clubs.findById(clubId).orElseThrow(() -> new NotFoundException("club", clubId));
  }
}
