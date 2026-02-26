package com.constructiq.api.invoice;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface InvoiceRepository extends JpaRepository<Invoice, UUID> {

    Optional<Invoice> findByInvoiceNumberIgnoreCase(String invoiceNumber);

    List<Invoice> findByInvoiceNumberIgnoreCaseAndSupplierIdIn(String invoiceNumber, List<UUID> supplierIds);
}

