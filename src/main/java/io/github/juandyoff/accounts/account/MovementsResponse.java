package io.github.juandyoff.accounts.account;

import io.github.juandyoff.accounts.ledger.EntryType;
import io.github.juandyoff.accounts.ledger.LedgerEntry;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.data.domain.Page;

public record MovementsResponse(List<Movement> items, int page, int size, long totalItems) {

  public record Movement(
      EntryType type,
      BigDecimal amount,
      BigDecimal balanceAfter,
      UUID transferId,
      Instant createdAt) {}

  static MovementsResponse from(Page<LedgerEntry> page) {
    List<Movement> items =
        page.getContent().stream()
            .map(
                entry ->
                    new Movement(
                        entry.getType(),
                        entry.getAmount(),
                        entry.getBalanceAfter(),
                        entry.getTransferId(),
                        entry.getCreatedAt()))
            .toList();
    return new MovementsResponse(items, page.getNumber(), page.getSize(), page.getTotalElements());
  }
}
