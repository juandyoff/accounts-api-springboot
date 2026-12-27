package io.github.juandyoff.accounts.account;

import java.math.BigDecimal;
import java.time.Instant;

public record AccountResponse(
    String number, String holderName, Currency currency, BigDecimal balance, Instant createdAt) {

  static AccountResponse from(Account account) {
    return new AccountResponse(
        account.getNumber(),
        account.getHolderName(),
        account.getCurrency(),
        account.getBalance(),
        account.getCreatedAt());
  }
}
