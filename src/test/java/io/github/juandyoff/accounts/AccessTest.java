package io.github.juandyoff.accounts;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
class AccessTest {

  private static final String ACCOUNT =
      "{\"holderName\":\"Rosa Quispe\",\"currency\":\"PEN\",\"openingDeposit\":10}";

  @Autowired MockMvc mvc;

  @Test
  void healthIsPublic() throws Exception {
    mvc.perform(get("/actuator/health"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.status").value("UP"));
  }

  @Test
  void theApiRequiresCredentials() throws Exception {
    mvc.perform(post("/api/v1/accounts").contentType(MediaType.APPLICATION_JSON).content(ACCOUNT))
        .andExpect(status().isUnauthorized())
        .andExpect(header().exists("WWW-Authenticate"))
        .andExpect(jsonPath("$.code").value("UNAUTHORIZED"));
  }

  @Test
  void rejectsAWrongPassword() throws Exception {
    mvc.perform(
            post("/api/v1/accounts")
                .with(httpBasic("api", "wrong"))
                .contentType(MediaType.APPLICATION_JSON)
                .content(ACCOUNT))
        .andExpect(status().isUnauthorized())
        .andExpect(jsonPath("$.code").value("UNAUTHORIZED"));
  }

  @Test
  void acceptsTheConfiguredCredentials() throws Exception {
    mvc.perform(
            post("/api/v1/accounts")
                .with(httpBasic("api", "test-password"))
                .contentType(MediaType.APPLICATION_JSON)
                .content(ACCOUNT))
        .andExpect(status().isCreated());
  }
}
