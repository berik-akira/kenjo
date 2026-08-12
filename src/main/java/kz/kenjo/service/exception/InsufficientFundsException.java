package kz.kenjo.service.exception;

public class InsufficientFundsException extends DomainException {

  public InsufficientFundsException(long balanceMinor, long requiredMinor) {
    super("insufficient funds: balance=" + balanceMinor + ", required=" + requiredMinor);
  }
}
