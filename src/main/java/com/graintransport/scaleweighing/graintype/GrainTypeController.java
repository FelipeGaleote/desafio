package com.graintransport.scaleweighing.graintype;

import com.graintransport.scaleweighing.common.dto.PageResponse;
import com.graintransport.scaleweighing.graintype.dto.GrainTypeRequest;
import com.graintransport.scaleweighing.graintype.dto.GrainTypeResponse;
import jakarta.validation.Valid;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/grain-types")
public class GrainTypeController {

    private final GrainTypeService grainTypeService;

    public GrainTypeController(GrainTypeService grainTypeService) {
        this.grainTypeService = grainTypeService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public GrainTypeResponse create(@Valid @RequestBody GrainTypeRequest request) {
        return GrainTypeResponse.from(grainTypeService.create(request));
    }

    @GetMapping("/{id}")
    public GrainTypeResponse getById(@PathVariable UUID id) {
        return GrainTypeResponse.from(grainTypeService.getById(id));
    }

    @GetMapping
    public PageResponse<GrainTypeResponse> list(Pageable pageable) {
        return PageResponse.of(grainTypeService.list(pageable).map(GrainTypeResponse::from));
    }

    @PutMapping("/{id}")
    public GrainTypeResponse update(@PathVariable UUID id, @Valid @RequestBody GrainTypeRequest request) {
        return GrainTypeResponse.from(grainTypeService.update(id, request));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public ResponseEntity<Void> deactivate(@PathVariable UUID id) {
        grainTypeService.deactivate(id);
        return ResponseEntity.noContent().build();
    }
}
