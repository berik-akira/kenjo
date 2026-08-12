package kz.kenjo.service;

import kz.kenjo.domain.Club;
import kz.kenjo.domain.Customer;
import kz.kenjo.domain.LoyaltyLevel;
import kz.kenjo.repository.ClubRepository;
import kz.kenjo.repository.CustomerRepository;
import kz.kenjo.service.exception.ConflictException;
import kz.kenjo.service.exception.NotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class CustomerService {

  private final CustomerRepository customers;
  private final ClubRepository clubs;
  private final PasswordEncoder passwordEncoder;

  @Transactional
  public Customer create(Long clubId, String login, String phone, String rawPassword) {
    Club club = clubs.findById(clubId).orElseThrow(() -> new NotFoundException("club", clubId));
    if (customers.existsByLogin(login)) {
      throw new ConflictException("login '" + login + "' is already taken");
    }
    Customer customer = new Customer();
    customer.setClub(club);
    customer.setLogin(login);
    customer.setPhone(phone);
    customer.setPasswordHash(passwordEncoder.encode(rawPassword));
    customer.setBalanceMinor(0L);
    customer.setLoyaltyLevel(LoyaltyLevel.BASE);
    return customers.save(customer);
  }

  @Transactional(readOnly = true)
  public Customer get(Long customerId) {
    return customers
        .findById(customerId)
        .orElseThrow(() -> new NotFoundException("customer", customerId));
  }

  @Transactional(readOnly = true)
  public Customer getByLogin(String login) {
    return customers.findByLogin(login).orElseThrow(() -> new NotFoundException("customer", login));
  }

  @Transactional
  public Customer changePassword(Long customerId, String rawPassword) {
    Customer customer = get(customerId);
    customer.setPasswordHash(passwordEncoder.encode(rawPassword));
    return customer;
  }

  @Transactional
  public Customer setLoyaltyLevel(Long customerId, LoyaltyLevel level) {
    Customer customer = get(customerId);
    customer.setLoyaltyLevel(level);
    return customer;
  }
}
