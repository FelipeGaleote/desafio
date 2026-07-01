package com.graintransport.scaleweighing.weighing;

import com.graintransport.scaleweighing.common.dto.PageResponse;
import com.graintransport.scaleweighing.common.dto.ReportFilter;
import com.graintransport.scaleweighing.weighing.dto.WeighingResponse;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/weighings")
public class WeighingController {

    private final WeighingService weighingService;

    public WeighingController(WeighingService weighingService) {
        this.weighingService = weighingService;
    }

    @GetMapping("/{id}")
    public WeighingResponse getById(@PathVariable UUID id) {
        return WeighingResponse.from(weighingService.getById(id));
    }

    @GetMapping
    public PageResponse<WeighingResponse> list(@ModelAttribute ReportFilter filter) {
        return PageResponse.of(weighingService.list(filter).map(WeighingResponse::from));
    }
}
