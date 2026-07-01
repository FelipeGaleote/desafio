package com.graintransport.scaleweighing.truck;

import com.graintransport.scaleweighing.truck.dto.TruckRequest;
import com.graintransport.scaleweighing.common.exception.BusinessRuleException;
import com.graintransport.scaleweighing.common.exception.ResourceNotFoundException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
@Transactional
public class TruckService {

    private final TruckRepository truckRepository;

    public TruckService(TruckRepository truckRepository) {
        this.truckRepository = truckRepository;
    }

    public Truck create(TruckRequest request) {
        String plate = request.plate().toUpperCase();
        if (truckRepository.existsByPlate(plate)) {
            throw new BusinessRuleException("A truck with plate already exists: " + plate);
        }
        Truck truck = new Truck(plate, request.model(), request.tareTons());
        return truckRepository.save(truck);
    }

    @Transactional(readOnly = true)
    public Truck getById(UUID id) {
        return truckRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Truck not found: " + id));
    }

    @Transactional(readOnly = true)
    public Page<Truck> list(Pageable pageable) {
        return truckRepository.findAll(pageable);
    }

    public Truck update(UUID id, TruckRequest request) {
        Truck truck = getById(id);
        String plate = request.plate().toUpperCase();
        if (!truck.getPlate().equals(plate) && truckRepository.existsByPlate(plate)) {
            throw new BusinessRuleException("A truck with plate already exists: " + plate);
        }
        truck.setPlate(plate);
        truck.setModel(request.model());
        truck.setTareTons(request.tareTons());
        return truck;
    }

    public void deactivate(UUID id) {
        Truck truck = getById(id);
        truck.setActive(false);
    }
}
