package kz.kenjo.repository;

import java.time.Instant;
import java.util.List;
import kz.kenjo.domain.AccountTx;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface AccountTxRepository extends JpaRepository<AccountTx, Long> {

  Page<AccountTx> findAllByCustomerIdOrderByCreatedAtDesc(Long customerId, Pageable pageable);

  /**
   * Сверка: баланс клиента обязан совпадать с суммой его транзакций.
   * Если разошлось — где-то баланс правили мимо журнала.
   */
  @Query("select coalesce(sum(t.amountMinor), 0) from AccountTx t where t.customer.id = :customerId")
  long sumByCustomer(@Param("customerId") Long customerId);

  /**
   * Сумма списаний за период в разрезе клуба — через клиента, у самой транзакции
   * клуба нет. Величина отрицательная, так как списания хранятся со знаком;
   * выручку получают инверсией.
   */
  @Query(
      """
      select coalesce(sum(t.amountMinor), 0) from AccountTx t
      where t.type = kz.kenjo.domain.TxType.SESSION_CHARGE
        and t.customer.club.id = :clubId
        and t.createdAt >= :from
        and t.createdAt < :to
      """)
  long sumOfChargesByClub(
      @Param("clubId") Long clubId, @Param("from") Instant from, @Param("to") Instant to);
}
