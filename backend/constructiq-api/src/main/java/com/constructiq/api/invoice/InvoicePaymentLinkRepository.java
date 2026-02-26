package com.constructiq.api.invoice;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface InvoicePaymentLinkRepository extends JpaRepository<InvoicePaymentLink, InvoicePaymentLinkId> {

    List<InvoicePaymentLink> findByIdInvoiceId(java.util.UUID invoiceId);
}

