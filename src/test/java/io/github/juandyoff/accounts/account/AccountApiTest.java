package io.github.juandyoff.accounts.account;

import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.matchesPattern;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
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
class AccountApiTest {

  @Autowired MockMvc mvc;

  @Test
  void opensAnAccountAndReadsItBack() throws Exception {
    String location =
        open("{\"holderName\":\" Rosa Quispe \",\"currency\":\"PEN\",\"openingDeposit\":1500.5}")
            .andExpect(status().isCreated())
            .andExpect(header().string("Location", matchesPattern("/api/v1/accounts/[0-9]{14}")))
            .andExpect(jsonPath("$.holderName").value("Rosa Quispe"))
            .andReturn()
            .getResponse()
            .getHeader("Location");

    mvc.perform(get(location))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.currency").value("PEN"))
        .andExpect(jsonPath("$.balance").value(1500.50));
  }

  @Test
  void acceptsAnAccountWithNoOpeningDeposit() throws Exception {
    open("{\"holderName\":\"Luis Rojas\",\"currency\":\"USD\",\"openingDeposit\":0}")
        .andExpect(status().isCreated())
        .andExpect(jsonPath("$.balance").value(0.0));
  }

  @Test
  void reportsEveryInvalidFieldAtOnce() throws Exception {
    open("{\"holderName\":\"  \",\"openingDeposit\":-1}")
        .andExpect(status().isBadRequest())
        .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
        .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"))
        .andExpect(
            jsonPath("$.errors[*].field")
                .value(containsInAnyOrder("holderName", "currency", "openingDeposit")));
  }

  @ParameterizedTest
  @ValueSource(strings = {"10.001", "1000000000000", "1e400"})
  void rejectsAmountsThatDoNotFitTheColumn(String amount) throws Exception {
    open("{\"holderName\":\"Luis\",\"currency\":\"PEN\",\"openingDeposit\":" + amount + "}")
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.errors[0].field").value("openingDeposit"));
  }

  @ParameterizedTest
  @ValueSource(
      strings = {
        "",
        "{not json",
        "{\"holderName\":\"Luis\",\"currency\":\"EUR\",\"openingDeposit\":1}"
      })
  void explainsUnreadableBodies(String body) throws Exception {
    open(body)
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.code").value("MALFORMED_REQUEST"));
  }

  @Test
  void answers404ForAWellFormedNumberThatDoesNotExist() throws Exception {
    mvc.perform(get("/api/v1/accounts/{n}", AccountNumbers.generate(99_999_999, Currency.PEN)))
        .andExpect(status().isNotFound())
        .andExpect(jsonPath("$.code").value("NOT_FOUND"));
  }

  @Test
  void answers400ForANumberWithWrongCheckDigits() throws Exception {
    mvc.perform(get("/api/v1/accounts/19100000042000"))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.errors[0].field").value("number"));
  }

  private ResultActions open(String body) throws Exception {
    return mvc.perform(
        post("/api/v1/accounts").contentType(MediaType.APPLICATION_JSON).content(body));
  }
}
