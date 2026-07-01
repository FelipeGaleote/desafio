package com.graintransport.scaleweighing.scale;

import com.graintransport.scaleweighing.scale.dto.ScaleRequest;
import com.graintransport.scaleweighing.common.exception.BusinessRuleException;
import com.graintransport.scaleweighing.common.exception.ResourceNotFoundException;
import com.graintransport.scaleweighing.branch.Branch;
import com.graintransport.scaleweighing.branch.BranchRepository;
import com.graintransport.scaleweighing.security.ApiKeyHasher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class ScaleService {

    private final ScaleRepository scaleRepository;
    private final BranchRepository branchRepository;
    private final ApiKeyHasher apiKeyHasher;

    public ScaleService(ScaleRepository scaleRepository, BranchRepository branchRepository, ApiKeyHasher apiKeyHasher) {
        this.scaleRepository = scaleRepository;
        this.branchRepository = branchRepository;
        this.apiKeyHasher = apiKeyHasher;
    }

    public record CreatedScale(Scale scale, String plainTextApiKey) {
    }

    public CreatedScale create(ScaleRequest request) {
        if (scaleRepository.existsById(request.id())) {
            throw new BusinessRuleException("A scale with id already exists: " + request.id());
        }
        Branch branch = branchRepository.findById(request.branchId())
                .orElseThrow(() -> new ResourceNotFoundException("Branch not found: " + request.branchId()));

        String plainTextKey = apiKeyHasher.generatePlainTextKey();
        String hash = apiKeyHasher.hash(plainTextKey);

        Scale scale = new Scale(request.id(), branch, request.description(), request.tareTons(), hash);
        scale = scaleRepository.save(scale);
        return new CreatedScale(scale, plainTextKey);
    }

    @Transactional(readOnly = true)
    public Scale getById(String id) {
        return scaleRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Scale not found: " + id));
    }

    @Transactional(readOnly = true)
    public Page<Scale> list(Pageable pageable) {
        return scaleRepository.findAll(pageable);
    }

    public Scale update(String id, ScaleRequest request) {
        Scale scale = getById(id);
        Branch branch = branchRepository.findById(request.branchId())
                .orElseThrow(() -> new ResourceNotFoundException("Branch not found: " + request.branchId()));
        scale.setBranch(branch);
        scale.setDescription(request.description());
        scale.setTareTons(request.tareTons());
        return scale;
    }

    public String rotateKey(String id) {
        Scale scale = getById(id);
        String plainTextKey = apiKeyHasher.generatePlainTextKey();
        scale.setApiKeyHash(apiKeyHasher.hash(plainTextKey));
        return plainTextKey;
    }

    public void deactivate(String id) {
        Scale scale = getById(id);
        scale.setActive(false);
    }
}
