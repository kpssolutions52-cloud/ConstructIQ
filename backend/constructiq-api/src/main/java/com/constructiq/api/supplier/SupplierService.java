package com.constructiq.api.supplier;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

@Service
public class SupplierService {

    private final SupplierRepository supplierRepository;

    public SupplierService(SupplierRepository supplierRepository) {
        this.supplierRepository = supplierRepository;
    }

    @Transactional(readOnly = true)
    public SupplierSearchResponse searchSuppliers(String query, int limit) {
        String term = query == null ? "" : query.trim();
        if (term.isEmpty()) {
            return new SupplierSearchResponse(List.of());
        }

        List<Supplier> byName = supplierRepository.findTop20ByNameContainingIgnoreCaseOrderByNameAsc(term);
        List<Supplier> byCode = supplierRepository.findTop20ByErpSupplierCodeContainingIgnoreCaseOrderByErpSupplierCodeAsc(term);

        List<Supplier> combined = new ArrayList<>();
        combined.addAll(byName);
        for (Supplier s : byCode) {
            if (!combined.contains(s)) {
                combined.add(s);
            }
        }

        if (limit > 0 && combined.size() > limit) {
            combined = combined.subList(0, limit);
        }

        List<SupplierSearchResponse.SupplierSummary> summaries = combined.stream()
            .map(SupplierMapper::toSummary)
            .toList();

        return new SupplierSearchResponse(summaries);
    }
}

