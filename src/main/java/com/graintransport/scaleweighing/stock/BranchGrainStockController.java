package com.graintransport.scaleweighing.stock;

import com.graintransport.scaleweighing.common.dto.PageResponse;
import com.graintransport.scaleweighing.stock.dto.BranchGrainStockRequest;
import com.graintransport.scaleweighing.stock.dto.BranchGrainStockResponse;
import jakarta.validation.Valid;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/grain-stocks")
public class BranchGrainStockController {

    private final BranchGrainStockService stockService;

    public BranchGrainStockController(BranchGrainStockService stockService) {
        this.stockService = stockService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public BranchGrainStockResponse create(@Valid @RequestBody BranchGrainStockRequest request) {
        return BranchGrainStockResponse.from(stockService.create(request));
    }

    @GetMapping
    public PageResponse<BranchGrainStockResponse> list(Pageable pageable) {
        return PageResponse.of(stockService.list(pageable).map(BranchGrainStockResponse::from));
    }

    @PutMapping("/{id}")
    public BranchGrainStockResponse update(@PathVariable UUID id, @Valid @RequestBody BranchGrainStockRequest request) {
        return BranchGrainStockResponse.from(stockService.update(id, request));
    }
}
