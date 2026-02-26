package com.constructiq.api.supplier;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface SupplierRepository extends JpaRepository<Supplier, UUID> {

    List<Supplier> findTop20ByNameContainingIgnoreCaseOrderByNameAsc(String namePart);

    List<Supplier> findTop20ByErpSupplierCodeContainingIgnoreCaseOrderByErpSupplierCodeAsc(String codePart);
}

