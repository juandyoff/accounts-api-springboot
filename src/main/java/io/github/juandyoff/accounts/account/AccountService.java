package io.github.juandyoff.accounts.account;

import io.github.juandyoff.accounts.error.NotFoundException;
import io.github.juandyoff.accounts.ledger.EntryType;
import io.github.juandyoff.accounts.ledger.LedgerEntry;
import io.github.juandyoff.accounts.ledger.LedgerRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AccountService {

  private final AccountRepository accounts;
  private final LedgerRepository ledger;

  public AccountService(AccountRepository accounts, LedgerRepository ledger) {
    this.accounts = accounts;
    this.ledger = ledger;
  }

  @Transactional
  public Account open(OpenAccountRequest request) {
    String number = AccountNumbers.generate(accounts.nextSequence(), request.currency());
    Account account =
        accounts.save(
            new Account(
                number,
                request.holderName().strip(),
                request.currency(),
                request.openingDeposit()));
    if (account.getBalance().signum() > 0) {
      ledger.save(new LedgerEntry(account, null, EntryType.OPENING, account.getBalance()));
    }
    return account;
  }

  @Transactional(readOnly = true)
  public Account get(String number) {
    return accounts
        .findByNumber(number)
        .orElseThrow(() -> new NotFoundException("Account " + number + " does not exist"));
  }

  @Transactional(readOnly = true)
  public Page<LedgerEntry> movements(String number, int page, int size) {
    return ledger.findByAccountIdOrderByIdDesc(get(number).getId(), PageRequest.of(page, size));
  }
}
