package io.github.juandyoff.accounts.transfer;

import io.github.juandyoff.accounts.account.Currency;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record TransferResponse(
    UUID id,
    String sourceAccount,
    String targetAccount,
    BigDecimal amount,
    Currency currency,
    String description,
    Instant createdAt) {

  static TransferResponse from(Transfer transfer) {
    return new TransferResponse(
        transfer.getId(),
        transfer.getSource().getNumber(),
        transfer.getTarget().getNumber(),
        transfer.getAmount(),
        transfer.getSource().getCurrency(),
        transfer.getDescription(),
        transfer.getCreatedAt());
  }
}
