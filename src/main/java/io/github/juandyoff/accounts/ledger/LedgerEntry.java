package io.github.juandyoff.accounts.ledger;

import io.github.juandyoff.accounts.account.Account;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.UUID;

/** One line of an account statement. Entries are only ever inserted. */
@Entity
public class LedgerEntry {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  private Long accountId;
  private UUID transferId;

  @Enumerated(EnumType.STRING)
  private EntryType type;

  private BigDecimal amount;
  private BigDecimal balanceAfter;
  private Instant createdAt;

  protected LedgerEntry() {}

  /**
   * Records a change already applied to the account, whose current balance is kept as a snapshot.
   */
  public LedgerEntry(Account account, UUID transferId, EntryType type, BigDecimal amount) {
    this.accountId = account.getId();
    this.transferId = transferId;
    this.type = type;
    this.amount = amount;
    this.balanceAfter = account.getBalance();
    this.createdAt = Instant.now().truncatedTo(ChronoUnit.MICROS);
  }

  public UUID getTransferId() {
    return transferId;
  }

  public EntryType getType() {
    return type;
  }

  public BigDecimal getAmount() {
    return amount;
  }

  public BigDecimal getBalanceAfter() {
    return balanceAfter;
  }

  public Instant getCreatedAt() {
    return createdAt;
  }
}
