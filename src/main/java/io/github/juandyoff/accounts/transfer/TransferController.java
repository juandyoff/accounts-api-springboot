package io.github.juandyoff.accounts.transfer;

import io.swagger.v3.oas.annotations.responses.ApiResponse;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/transfers")
public class TransferController {

  private static final Logger log = LoggerFactory.getLogger(TransferController.class);

  private final TransferService service;

  public TransferController(TransferService service) {
    this.service = service;
  }

  @PostMapping
  @ApiResponse(responseCode = "201", description = "Created", useReturnTypeSchema = true)
  public ResponseEntity<TransferResponse> createTransfer(
      @Valid @RequestBody TransferRequest request) {
    TransferResponse transfer = TransferResponse.from(service.execute(request));
    // Logged here, after the commit, so the line never announces a transfer that rolled back.
    log.atInfo()
        .addKeyValue("transferId", transfer.id())
        .addKeyValue("amount", transfer.amount())
        .addKeyValue("currency", transfer.currency())
        .log("Transfer completed");
    return ResponseEntity.created(URI.create("/api/v1/transfers/" + transfer.id())).body(transfer);
  }

  @GetMapping("/{id}")
  public TransferResponse getTransfer(@PathVariable UUID id) {
    return TransferResponse.from(service.get(id));
  }
}
