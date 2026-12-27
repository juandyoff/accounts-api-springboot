package io.github.juandyoff.accounts.transfer;

import io.github.juandyoff.accounts.account.Account;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.ManyToOne;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.UUID;

@Entity
public class Transfer {

  @Id
  @GeneratedValue(strategy = GenerationType.UUID)
  private UUID id;

  @ManyToOne(fetch = FetchType.LAZY)
  private Account source;

  @ManyToOne(fetch = FetchType.LAZY)
  private Account target;

  private BigDecimal amount;
  private String description;
  private Instant createdAt;

  protected Transfer() {}

  public Transfer(Account source, Account target, BigDecimal amount, String description) {
    this.source = source;
    this.target = target;
    this.amount = amount;
    this.description = description;
    this.createdAt = Instant.now().truncatedTo(ChronoUnit.MICROS);
  }

  public UUID getId() {
    return id;
  }

  public Account getSource() {
    return source;
  }

  public Account getTarget() {
    return target;
  }

  public BigDecimal getAmount() {
    return amount;
  }

  public String getDescription() {
    return description;
  }

  public Instant getCreatedAt() {
    return createdAt;
  }
}
