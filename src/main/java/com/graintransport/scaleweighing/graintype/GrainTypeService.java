package com.graintransport.scaleweighing.graintype;

import com.graintransport.scaleweighing.common.exception.BusinessRuleException;
import com.graintransport.scaleweighing.common.exception.ResourceNotFoundException;
import com.graintransport.scaleweighing.graintype.dto.GrainTypeRequest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
@Transactional
public class GrainTypeService {

    private final GrainTypeRepository grainTypeRepository;

    public GrainTypeService(GrainTypeRepository grainTypeRepository) {
        this.grainTypeRepository = grainTypeRepository;
    }

    public GrainType create(GrainTypeRequest request) {
        if (grainTypeRepository.existsByCode(request.code())) {
            throw new BusinessRuleException("A grain type with code already exists: " + request.code());
        }
        GrainType grainType = new GrainType(request.name(), request.code(), request.costPerTon());
        return grainTypeRepository.save(grainType);
    }

    @Transactional(readOnly = true)
    public GrainType getById(UUID id) {
        return grainTypeRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Grain type not found: " + id));
    }

    @Transactional(readOnly = true)
    public Page<GrainType> list(Pageable pageable) {
        return grainTypeRepository.findAll(pageable);
    }

    public GrainType update(UUID id, GrainTypeRequest request) {
        GrainType grainType = getById(id);
        if (!grainType.getCode().equals(request.code()) && grainTypeRepository.existsByCode(request.code())) {
            throw new BusinessRuleException("A grain type with code already exists: " + request.code());
        }
        grainType.setName(request.name());
        grainType.setCode(request.code());
        grainType.setCostPerTon(request.costPerTon());
        return grainType;
    }

    public void deactivate(UUID id) {
        GrainType grainType = getById(id);
        grainType.setActive(false);
    }
}
