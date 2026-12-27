package io.github.juandyoff.accounts;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
class OpenApiContractTest {

  private static final Path CONTRACT = Path.of("docs", "openapi.yaml");

  @Autowired MockMvc mvc;

  /** Run with -Dopenapi.update=true to rewrite the file after an intended change. */
  @Test
  void theCommittedContractMatchesTheCode() throws Exception {
    String current =
        new String(
            mvc.perform(get("/v3/api-docs.yaml"))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsByteArray(),
            StandardCharsets.UTF_8);
    if (Boolean.getBoolean("openapi.update")) {
      Files.writeString(CONTRACT, current);
    }
    assertThat(CONTRACT).hasContent(current);
  }
}
