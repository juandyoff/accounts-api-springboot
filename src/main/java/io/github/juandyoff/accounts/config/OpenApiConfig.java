package io.github.juandyoff.accounts.config;

import io.swagger.v3.core.converter.ModelConverters;
import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.enums.SecuritySchemeType;
import io.swagger.v3.oas.annotations.info.Info;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.security.SecurityScheme;
import io.swagger.v3.oas.annotations.servers.Server;
import io.swagger.v3.oas.models.Operation;
import io.swagger.v3.oas.models.media.Content;
import io.swagger.v3.oas.models.media.MediaType;
import io.swagger.v3.oas.models.media.Schema;
import io.swagger.v3.oas.models.responses.ApiResponse;
import java.util.List;
import org.springdoc.core.customizers.OpenApiCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
@OpenAPIDefinition(
    info =
        @Info(
            title = "Accounts API",
            version = "v1",
            description = "Bank accounts and atomic transfers"),
    servers = @Server(url = "/"),
    security = @SecurityRequirement(name = "basic"))
@SecurityScheme(name = "basic", type = SecuritySchemeType.HTTP, scheme = "basic")
public class OpenApiConfig {

  /** Shape of every error body, as built by ApiExceptionHandler. */
  record Problem(
      String type,
      String title,
      int status,
      String detail,
      String instance,
      String code,
      List<FieldProblem> errors) {

    record FieldProblem(String field, String message) {}
  }

  @Bean
  OpenApiCustomizer errorResponses() {
    return api -> {
      ModelConverters.getInstance(true)
          .readAll(Problem.class)
          .forEach((name, schema) -> api.getComponents().addSchemas(name, schema));
      api.getPaths().values().stream()
          .flatMap(path -> path.readOperations().stream())
          .forEach(OpenApiConfig::describeErrors);
    };
  }

  private static void describeErrors(Operation operation) {
    Content problem =
        new Content()
            .addMediaType(
                "application/problem+json",
                new MediaType().schema(new Schema<>().$ref("#/components/schemas/Problem")));
    operation
        .getResponses()
        .addApiResponse(
            "4XX",
            new ApiResponse()
                .description("Rejected; `code` identifies the reason")
                .content(problem))
        .addApiResponse(
            "5XX", new ApiResponse().description("Failed; nothing was changed").content(problem));
  }
}
