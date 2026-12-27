package io.github.juandyoff.accounts.account;

import io.github.juandyoff.accounts.error.NotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AccountService {

  private final AccountRepository accounts;

  public AccountService(AccountRepository accounts) {
    this.accounts = accounts;
  }

  @Transactional
  public Account open(OpenAccountRequest request) {
    String number = AccountNumbers.generate(accounts.nextSequence(), request.currency());
    return accounts.save(
        new Account(
            number, request.holderName().strip(), request.currency(), request.openingDeposit()));
  }

  @Transactional(readOnly = true)
  public Account get(String number) {
    return accounts
        .findByNumber(number)
        .orElseThrow(() -> new NotFoundException("Account " + number + " does not exist"));
  }
}
