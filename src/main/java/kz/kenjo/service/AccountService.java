package kz.kenjo.service;

import kz.kenjo.domain.AccountTx;
import kz.kenjo.domain.Customer;
import kz.kenjo.domain.GameSession;
import kz.kenjo.domain.TxType;
import kz.kenjo.repository.AccountTxRepository;
import kz.kenjo.repository.CustomerRepository;
import kz.kenjo.service.exception.InsufficientFundsException;
import kz.kenjo.service.exception.NotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Единственное место, где меняется баланс. Любое движение денег обязано пройти
 * отсюда, иначе баланс разойдётся с журналом {@link AccountTx} и сверка
 * {@code AccountTxRepository#sumByCustomer} перестанет сходиться.
 */
@Service
@RequiredArgsConstructor
public class AccountService {

  private final CustomerRepository customers;
  private final AccountTxRepository transactions;

  @Transactional
  public Customer deposit(Long customerId, long amountMinor, String comment) {
    if (amountMinor <= 0) {
      throw new IllegalArgumentException("deposit must be positive: " + amountMinor);
    }
    Customer customer =
        customers.findById(customerId).orElseThrow(() -> new NotFoundException("customer", customerId));
    customer.setBalanceMinor(customer.getBalanceMinor() + amountMinor);
    journal(customer, TxType.DEPOSIT, amountMinor, null, comment);
    return customer;
  }

  /** Строгое списание: не хватило денег — операция не проходит целиком. */
  @Transactional
  public void charge(Customer customer, long amountMinor, GameSession session, String comment) {
    if (amountMinor <= 0) {
      throw new IllegalArgumentException("charge must be positive: " + amountMinor);
    }
    if (customer.getBalanceMinor() < amountMinor) {
      throw new InsufficientFundsException(customer.getBalanceMinor(), amountMinor);
    }
    applyCharge(customer, amountMinor, session, comment);
  }

  /**
   * Списывает сколько получится, но не больше остатка, и возвращает списанное.
   * Нужно биллингу: когда деньги кончились посреди минуты, сессию надо закрыть,
   * а не уронить весь тик исключением.
   */
  @Transactional
  public long chargeAtMost(Customer customer, long amountMinor, GameSession session, String comment) {
    long charged = Math.min(Math.max(amountMinor, 0L), customer.getBalanceMinor());
    if (charged == 0L) {
      return 0L;
    }
    applyCharge(customer, charged, session, comment);
    return charged;
  }

  @Transactional
  public AccountTx bonus(Long customerId, long amountMinor, String comment) {
    if (amountMinor <= 0) {
      throw new IllegalArgumentException("bonus must be positive: " + amountMinor);
    }
    Customer customer =
        customers.findById(customerId).orElseThrow(() -> new NotFoundException("customer", customerId));
    customer.setBalanceMinor(customer.getBalanceMinor() + amountMinor);
    return journal(customer, TxType.BONUS, amountMinor, null, comment);
  }

  @Transactional(readOnly = true)
  public long reconcile(Long customerId) {
    Customer customer =
        customers.findById(customerId).orElseThrow(() -> new NotFoundException("customer", customerId));
    return customer.getBalanceMinor() - transactions.sumByCustomer(customerId);
  }

  private void applyCharge(Customer customer, long amountMinor, GameSession session, String comment) {
    customer.setBalanceMinor(customer.getBalanceMinor() - amountMinor);
    journal(customer, TxType.SESSION_CHARGE, -amountMinor, session, comment);
  }

  private AccountTx journal(
      Customer customer, TxType type, long signedAmountMinor, GameSession session, String comment) {
    AccountTx tx = new AccountTx();
    tx.setCustomer(customer);
    tx.setType(type);
    tx.setAmountMinor(signedAmountMinor);
    tx.setSession(session);
    tx.setComment(comment);
    return transactions.save(tx);
  }
}
