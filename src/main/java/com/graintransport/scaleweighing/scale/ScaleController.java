package com.graintransport.scaleweighing.scale;

import com.graintransport.scaleweighing.scale.dto.ScaleCreatedResponse;
import com.graintransport.scaleweighing.scale.dto.ScaleRequest;
import com.graintransport.scaleweighing.scale.dto.ScaleResponse;
import com.graintransport.scaleweighing.common.dto.PageResponse;
import jakarta.validation.Valid;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/scales")
public class ScaleController {

    private final ScaleService scaleService;

    public ScaleController(ScaleService scaleService) {
        this.scaleService = scaleService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ScaleCreatedResponse create(@Valid @RequestBody ScaleRequest request) {
        ScaleService.CreatedScale created = scaleService.create(request);
        return new ScaleCreatedResponse(ScaleResponse.from(created.scale()), created.plainTextApiKey());
    }

    @GetMapping("/{id}")
    public ScaleResponse getById(@PathVariable String id) {
        return ScaleResponse.from(scaleService.getById(id));
    }

    @GetMapping
    public PageResponse<ScaleResponse> list(Pageable pageable) {
        return PageResponse.of(scaleService.list(pageable).map(ScaleResponse::from));
    }

    @PutMapping("/{id}")
    public ScaleResponse update(@PathVariable String id, @Valid @RequestBody ScaleRequest request) {
        return ScaleResponse.from(scaleService.update(id, request));
    }

    @PostMapping("/{id}/rotate-key")
    public ScaleCreatedResponse rotateKey(@PathVariable String id) {
        String newKey = scaleService.rotateKey(id);
        return new ScaleCreatedResponse(ScaleResponse.from(scaleService.getById(id)), newKey);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public ResponseEntity<Void> deactivate(@PathVariable String id) {
        scaleService.deactivate(id);
        return ResponseEntity.noContent().build();
    }
}
