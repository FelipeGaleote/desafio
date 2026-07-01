package com.graintransport.scaleweighing.transaction;

import com.graintransport.scaleweighing.common.dto.PageResponse;
import com.graintransport.scaleweighing.transaction.dto.TransportTransactionRequest;
import com.graintransport.scaleweighing.transaction.dto.TransportTransactionResponse;
import jakarta.validation.Valid;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/transport-transactions")
public class TransportTransactionController {

    private final TransportTransactionService transactionService;

    public TransportTransactionController(TransportTransactionService transactionService) {
        this.transactionService = transactionService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public TransportTransactionResponse create(@Valid @RequestBody TransportTransactionRequest request) {
        return TransportTransactionResponse.from(transactionService.create(request));
    }

    @GetMapping("/{id}")
    public TransportTransactionResponse getById(@PathVariable UUID id) {
        return TransportTransactionResponse.from(transactionService.getById(id));
    }

    @GetMapping
    public PageResponse<TransportTransactionResponse> list(Pageable pageable) {
        return PageResponse.of(transactionService.list(pageable).map(TransportTransactionResponse::from));
    }

    @PostMapping("/{id}/cancel")
    public TransportTransactionResponse cancel(@PathVariable UUID id) {
        return TransportTransactionResponse.from(transactionService.cancel(id));
    }
}
