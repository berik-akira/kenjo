package kz.kenjo.repository;

import java.util.List;
import java.util.Optional;
import kz.kenjo.domain.Customer;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CustomerRepository extends JpaRepository<Customer, Long> {

  /** Логин уникален глобально — клуб для входа знать не нужно. */
  Optional<Customer> findByLogin(String login);

  boolean existsByLogin(String login);

  List<Customer> findAllByClubIdOrderByLoginAsc(Long clubId);

  /** Поиск по началу логина или телефона — для строки поиска в админке. */
  List<Customer> findTop50ByClubIdAndLoginStartingWithIgnoreCaseOrderByLoginAsc(
      Long clubId, String loginPrefix);
}
