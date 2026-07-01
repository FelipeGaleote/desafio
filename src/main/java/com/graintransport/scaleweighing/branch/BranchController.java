package com.graintransport.scaleweighing.branch;

import com.graintransport.scaleweighing.common.dto.PageResponse;
import com.graintransport.scaleweighing.branch.dto.BranchRequest;
import com.graintransport.scaleweighing.branch.dto.BranchResponse;
import jakarta.validation.Valid;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/branches")
public class BranchController {

    private final BranchService branchService;

    public BranchController(BranchService branchService) {
        this.branchService = branchService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public BranchResponse create(@Valid @RequestBody BranchRequest request) {
        return BranchResponse.from(branchService.create(request));
    }

    @GetMapping("/{id}")
    public BranchResponse getById(@PathVariable UUID id) {
        return BranchResponse.from(branchService.getById(id));
    }

    @GetMapping
    public PageResponse<BranchResponse> list(Pageable pageable) {
        return PageResponse.of(branchService.list(pageable).map(BranchResponse::from));
    }

    @PutMapping("/{id}")
    public BranchResponse update(@PathVariable UUID id, @Valid @RequestBody BranchRequest request) {
        return BranchResponse.from(branchService.update(id, request));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public ResponseEntity<Void> deactivate(@PathVariable UUID id) {
        branchService.deactivate(id);
        return ResponseEntity.noContent().build();
    }
}
