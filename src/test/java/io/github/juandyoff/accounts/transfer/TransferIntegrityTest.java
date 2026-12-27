package io.github.juandyoff.accounts.transfer;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.doThrow;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

import io.github.juandyoff.accounts.account.AccountRepository;
import io.github.juandyoff.accounts.account.AccountService;
import io.github.juandyoff.accounts.account.Currency;
import io.github.juandyoff.accounts.account.OpenAccountRequest;
import io.github.juandyoff.accounts.error.BusinessRuleException;
import io.github.juandyoff.accounts.ledger.EntryType;
import io.github.juandyoff.accounts.ledger.LedgerEntry;
import io.github.juandyoff.accounts.ledger.LedgerRepository;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.support.TransactionTemplate;

@SpringBootTest
@AutoConfigureMockMvc
class TransferIntegrityTest {

  @Autowired MockMvc mvc;
  @Autowired TransferService service;
  @Autowired AccountService accounts;
  @Autowired AccountRepository accountRepository;
  @Autowired TransferRepository transfers;
  @Autowired TransactionTemplate transaction;
  @MockitoSpyBean LedgerRepository ledger;

  @Test
  void rollsEverythingBackWhenTheLastWriteFails() {
    String source = open("100.00");
    String target = open("0");
    long transfersBefore = transfers.count();
    doThrow(new IllegalStateException("disk full"))
        .when(ledger)
        .save(argThat(entry -> entry != null && entry.getType() == EntryType.TRANSFER_IN));

    assertThatThrownBy(() -> service.execute(request(source, target, "40.00")))
        .hasMessageContaining("disk full");

    assertThat(balance(source)).isEqualByComparingTo("100.00");
    assertThat(balance(target)).isEqualByComparingTo("0");
    assertThat(transfers.count()).isEqualTo(transfersBefore);
    assertThat(movements(source)).hasSize(1);
  }

  @Test
  void concurrentWithdrawalsNeverOverdraw() throws Exception {
    String source = open("500.00");
    String target = open("0");

    List<Boolean> outcomes = runTogether(20, i -> attempt(request(source, target, "100.00")));

    assertThat(outcomes).filteredOn(succeeded -> succeeded).hasSize(5);
    assertThat(balance(source)).isEqualByComparingTo("0");
    assertThat(balance(target)).isEqualByComparingTo("500.00");
    assertLedgerMatchesBalance(source);
    assertLedgerMatchesBalance(target);
  }

  @Test
  void oppositeTransfersNeitherDeadlockNorLoseMoney() throws Exception {
    String a = open("1000.00");
    String b = open("1000.00");

    List<Boolean> outcomes =
        runTogether(100, i -> attempt(i % 2 == 0 ? request(a, b, "3.00") : request(b, a, "1.00")));

    assertThat(outcomes).doesNotContain(false);
    assertThat(balance(a)).isEqualByComparingTo("900.00");
    assertThat(balance(b)).isEqualByComparingTo("1100.00");
    assertLedgerMatchesBalance(a);
    assertLedgerMatchesBalance(b);
  }

  @Test
  void answers503WhenAnAccountStaysLocked() {
    String source = open("100.00");
    String target = open("0");

    MockHttpServletResponse response =
        transaction.execute(
            status -> {
              accountRepository.findByNumberForUpdate(source).orElseThrow();
              return CompletableFuture.supplyAsync(() -> postTransfer(source, target)).join();
            });

    assertThat(response.getStatus()).isEqualTo(503);
    assertThat(balance(source)).isEqualByComparingTo("100.00");
  }

  private interface Task {
    boolean run(int index);
  }

  private static List<Boolean> runTogether(int count, Task task) throws Exception {
    ExecutorService pool = Executors.newFixedThreadPool(8);
    try {
      List<Callable<Boolean>> calls = new ArrayList<>();
      for (int i = 0; i < count; i++) {
        int index = i;
        calls.add(() -> task.run(index));
      }
      List<Boolean> outcomes = new ArrayList<>();
      for (Future<Boolean> future : pool.invokeAll(calls)) {
        outcomes.add(future.get());
      }
      return outcomes;
    } finally {
      pool.shutdownNow();
    }
  }

  private boolean attempt(TransferRequest request) {
    try {
      service.execute(request);
      return true;
    } catch (BusinessRuleException e) {
      assertThat(e.getCode()).isEqualTo("INSUFFICIENT_FUNDS");
      return false;
    }
  }

  private MockHttpServletResponse postTransfer(String source, String target) {
    String body =
        """
        {"sourceAccount":"%s","targetAccount":"%s","amount":10,"currency":"PEN"}
        """
            .formatted(source, target);
    try {
      return mvc.perform(
              post("/api/v1/transfers")
                  .with(user("api"))
                  .contentType(MediaType.APPLICATION_JSON)
                  .content(body))
          .andReturn()
          .getResponse();
    } catch (Exception e) {
      throw new IllegalStateException(e);
    }
  }

  private String open(String deposit) {
    return accounts
        .open(new OpenAccountRequest("Test Holder", Currency.PEN, new BigDecimal(deposit)))
        .getNumber();
  }

  private static TransferRequest request(String source, String target, String amount) {
    return new TransferRequest(source, target, new BigDecimal(amount), Currency.PEN, null);
  }

  private BigDecimal balance(String number) {
    return accounts.get(number).getBalance();
  }

  private List<LedgerEntry> movements(String number) {
    return accounts.movements(number, 0, 200).getContent();
  }

  private void assertLedgerMatchesBalance(String number) {
    BigDecimal total =
        movements(number).stream()
            .map(
                entry ->
                    entry.getType() == EntryType.TRANSFER_OUT
                        ? entry.getAmount().negate()
                        : entry.getAmount())
            .reduce(BigDecimal.ZERO, BigDecimal::add);
    assertThat(total).isEqualByComparingTo(balance(number));
  }
}
