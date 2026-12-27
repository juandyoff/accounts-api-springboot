package io.github.juandyoff.accounts.transfer;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import io.github.juandyoff.accounts.account.AccountService;
import io.github.juandyoff.accounts.account.Currency;
import io.github.juandyoff.accounts.account.OpenAccountRequest;
import java.math.BigDecimal;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

@SpringBootTest
@AutoConfigureMockMvc
@WithMockUser
class TransferApiTest {

  @Autowired MockMvc mvc;
  @Autowired AccountService accounts;

  String rosa;
  String luis;

  @BeforeEach
  void openAccounts() {
    rosa = open("Rosa Quispe", Currency.PEN, "1000.00");
    luis = open("Luis Rojas", Currency.PEN, "50.00");
  }

  @Test
  void movesMoneyAndRecordsBothSides() throws Exception {
    String location =
        transfer(rosa, luis, "250.75", "PEN")
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.amount").value(250.75))
            .andExpect(jsonPath("$.description").value("rent"))
            .andReturn()
            .getResponse()
            .getHeader("Location");

    assertBalance(rosa, "749.25");
    assertBalance(luis, "300.75");
    mvc.perform(get(location))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.sourceAccount").value(rosa))
        .andExpect(jsonPath("$.targetAccount").value(luis));
    mvc.perform(get("/api/v1/accounts/{n}/movements", rosa))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.totalItems").value(2))
        .andExpect(jsonPath("$.items[0].type").value("TRANSFER_OUT"))
        .andExpect(jsonPath("$.items[0].balanceAfter").value(749.25))
        .andExpect(jsonPath("$.items[1].type").value("OPENING"));
    mvc.perform(get("/api/v1/accounts/{n}/movements", luis))
        .andExpect(jsonPath("$.items[0].type").value("TRANSFER_IN"))
        .andExpect(jsonPath("$.items[0].balanceAfter").value(300.75));
  }

  @Test
  void canEmptyTheAccountButNotOverdrawIt() throws Exception {
    transfer(rosa, luis, "1000.01", "PEN")
        .andExpect(status().isUnprocessableContent())
        .andExpect(jsonPath("$.code").value("INSUFFICIENT_FUNDS"));
    assertBalance(rosa, "1000.00");

    transfer(rosa, luis, "1000", "PEN").andExpect(status().isCreated());
    assertBalance(rosa, "0.00");
  }

  @Test
  void rejectsTransfersToTheSameAccount() throws Exception {
    transfer(rosa, rosa, "10", "PEN")
        .andExpect(status().isUnprocessableContent())
        .andExpect(jsonPath("$.code").value("SAME_ACCOUNT"));
  }

  @ParameterizedTest
  @CsvSource({"50000.00, INSUFFICIENT_FUNDS", "50000.01, LIMIT_EXCEEDED"})
  void appliesTheLimitPerTransfer(String amount, String code) throws Exception {
    transfer(rosa, luis, amount, "PEN")
        .andExpect(status().isUnprocessableContent())
        .andExpect(jsonPath("$.code").value(code));
  }

  @Test
  void rejectsMixedCurrencies() throws Exception {
    String dollars = open("Rosa Quispe", Currency.USD, "10.00");

    for (String currency : new String[] {"PEN", "USD"}) {
      transfer(rosa, dollars, "1", currency)
          .andExpect(status().isUnprocessableContent())
          .andExpect(jsonPath("$.code").value("CURRENCY_MISMATCH"));
    }
    assertBalance(rosa, "1000.00");
  }

  @Test
  void validatesBeforeTouchingAnyAccount() throws Exception {
    transfer("123", luis, "0", "PEN")
        .andExpect(status().isBadRequest())
        .andExpect(
            jsonPath("$.errors[*].field").value(containsInAnyOrder("sourceAccount", "amount")));
  }

  @Test
  void answers404ForUnknownTransfers() throws Exception {
    mvc.perform(get("/api/v1/transfers/8d7a1c1e-0000-4000-8000-000000000000"))
        .andExpect(status().isNotFound());
    mvc.perform(get("/api/v1/transfers/not-a-uuid"))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.code").value("BAD_REQUEST"));
  }

  @Test
  void frameworkErrorsAlsoCarryACode() throws Exception {
    mvc.perform(put("/api/v1/transfers"))
        .andExpect(status().isMethodNotAllowed())
        .andExpect(jsonPath("$.code").value("METHOD_NOT_ALLOWED"));
  }

  @ParameterizedTest
  @ValueSource(strings = {"page=-1", "size=0", "size=101"})
  void boundsThePageOfMovements(String query) throws Exception {
    mvc.perform(get("/api/v1/accounts/" + rosa + "/movements?" + query))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"));
  }

  private String open(String holder, Currency currency, String deposit) {
    return accounts
        .open(new OpenAccountRequest(holder, currency, new BigDecimal(deposit)))
        .getNumber();
  }

  private ResultActions transfer(String source, String target, String amount, String currency)
      throws Exception {
    String body =
        """
        {"sourceAccount":"%s","targetAccount":"%s","amount":%s,"currency":"%s","description":"rent"}
        """
            .formatted(source, target, amount, currency);
    return mvc.perform(
        post("/api/v1/transfers").contentType(MediaType.APPLICATION_JSON).content(body));
  }

  private void assertBalance(String number, String expected) {
    assertThat(accounts.get(number).getBalance()).isEqualTo(new BigDecimal(expected));
  }
}
