package io.github.juandyoff.accounts.transfer;

import io.github.juandyoff.accounts.account.Account;
import io.github.juandyoff.accounts.account.AccountRepository;
import io.github.juandyoff.accounts.error.BusinessRuleException;
import io.github.juandyoff.accounts.error.NotFoundException;
import io.github.juandyoff.accounts.ledger.EntryType;
import io.github.juandyoff.accounts.ledger.LedgerEntry;
import io.github.juandyoff.accounts.ledger.LedgerRepository;
import java.math.BigDecimal;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class TransferService {

  private final AccountRepository accounts;
  private final TransferRepository transfers;
  private final LedgerRepository ledger;
  private final BigDecimal maxAmount;

  public TransferService(
      AccountRepository accounts,
      TransferRepository transfers,
      LedgerRepository ledger,
      @Value("${transfers.max-amount}") BigDecimal maxAmount) {
    this.accounts = accounts;
    this.transfers = transfers;
    this.ledger = ledger;
    this.maxAmount = maxAmount;
  }

  @Transactional
  public Transfer execute(TransferRequest request) {
    BigDecimal amount = request.amount().setScale(2);
    if (request.sourceAccount().equals(request.targetAccount())) {
      throw new BusinessRuleException("SAME_ACCOUNT", "Source and target must be different");
    }
    if (amount.compareTo(maxAmount) > 0) {
      throw new BusinessRuleException(
          "LIMIT_EXCEEDED", "The limit per transfer is " + maxAmount.toPlainString());
    }

    // Always lock in account number order: A->B and B->A running together cannot deadlock.
    boolean sourceFirst = request.sourceAccount().compareTo(request.targetAccount()) < 0;
    Account first = lock(sourceFirst ? request.sourceAccount() : request.targetAccount());
    Account second = lock(sourceFirst ? request.targetAccount() : request.sourceAccount());
    Account source = sourceFirst ? first : second;
    Account target = sourceFirst ? second : first;

    if (source.getCurrency() != request.currency() || target.getCurrency() != request.currency()) {
      throw new BusinessRuleException(
          "CURRENCY_MISMATCH", "Both accounts must be in " + request.currency());
    }

    source.debit(amount);
    target.credit(amount);
    Transfer transfer = transfers.save(new Transfer(source, target, amount, request.description()));
    ledger.save(new LedgerEntry(source, transfer.getId(), EntryType.TRANSFER_OUT, amount));
    ledger.save(new LedgerEntry(target, transfer.getId(), EntryType.TRANSFER_IN, amount));
    return transfer;
  }

  @Transactional(readOnly = true)
  public Transfer get(UUID id) {
    return transfers
        .findWithAccounts(id)
        .orElseThrow(() -> new NotFoundException("Transfer " + id + " does not exist"));
  }

  private Account lock(String number) {
    return accounts
        .findByNumberForUpdate(number)
        .orElseThrow(() -> new NotFoundException("Account " + number + " does not exist"));
  }
}
