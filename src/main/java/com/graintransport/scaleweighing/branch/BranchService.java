package com.graintransport.scaleweighing.branch;

import com.graintransport.scaleweighing.common.exception.BusinessRuleException;
import com.graintransport.scaleweighing.common.exception.ResourceNotFoundException;
import com.graintransport.scaleweighing.branch.dto.BranchRequest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
@Transactional
public class BranchService {

    private final BranchRepository branchRepository;

    public BranchService(BranchRepository branchRepository) {
        this.branchRepository = branchRepository;
    }

    public Branch create(BranchRequest request) {
        if (branchRepository.existsByCode(request.code())) {
            throw new BusinessRuleException("A branch with code already exists: " + request.code());
        }
        Branch branch = new Branch(request.name(), request.code(), request.city(), request.state().toUpperCase());
        return branchRepository.save(branch);
    }

    @Transactional(readOnly = true)
    public Branch getById(UUID id) {
        return branchRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Branch not found: " + id));
    }

    @Transactional(readOnly = true)
    public Page<Branch> list(Pageable pageable) {
        return branchRepository.findAll(pageable);
    }

    public Branch update(UUID id, BranchRequest request) {
        Branch branch = getById(id);
        if (!branch.getCode().equals(request.code()) && branchRepository.existsByCode(request.code())) {
            throw new BusinessRuleException("A branch with code already exists: " + request.code());
        }
        branch.setName(request.name());
        branch.setCode(request.code());
        branch.setCity(request.city());
        branch.setState(request.state().toUpperCase());
        return branch;
    }

    public void deactivate(UUID id) {
        Branch branch = getById(id);
        branch.setActive(false);
    }
}
