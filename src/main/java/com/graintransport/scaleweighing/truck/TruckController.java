package com.graintransport.scaleweighing.truck;

import com.graintransport.scaleweighing.truck.dto.TruckRequest;
import com.graintransport.scaleweighing.truck.dto.TruckResponse;
import com.graintransport.scaleweighing.common.dto.PageResponse;
import jakarta.validation.Valid;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/trucks")
public class TruckController {

    private final TruckService truckService;

    public TruckController(TruckService truckService) {
        this.truckService = truckService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public TruckResponse create(@Valid @RequestBody TruckRequest request) {
        return TruckResponse.from(truckService.create(request));
    }

    @GetMapping("/{id}")
    public TruckResponse getById(@PathVariable UUID id) {
        return TruckResponse.from(truckService.getById(id));
    }

    @GetMapping
    public PageResponse<TruckResponse> list(Pageable pageable) {
        return PageResponse.of(truckService.list(pageable).map(TruckResponse::from));
    }

    @PutMapping("/{id}")
    public TruckResponse update(@PathVariable UUID id, @Valid @RequestBody TruckRequest request) {
        return TruckResponse.from(truckService.update(id, request));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public ResponseEntity<Void> deactivate(@PathVariable UUID id) {
        truckService.deactivate(id);
        return ResponseEntity.noContent().build();
    }
}
