package com.constructiq.api.invoice;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Service
public class InvoiceService {

    private final InvoiceRepository invoiceRepository;
    private final PaymentRepository paymentRepository;
    private final InvoicePaymentLinkRepository linkRepository;

    public InvoiceService(
        InvoiceRepository invoiceRepository,
        PaymentRepository paymentRepository,
        InvoicePaymentLinkRepository linkRepository
    ) {
        this.invoiceRepository = invoiceRepository;
        this.paymentRepository = paymentRepository;
        this.linkRepository = linkRepository;
    }

    @Transactional(readOnly = true)
    public InvoiceStatusResponse getInvoiceStatus(String invoiceNumber) {
        Invoice invoice = invoiceRepository.findByInvoiceNumberIgnoreCase(invoiceNumber)
            .orElseThrow(() -> new InvoiceNotFoundException(invoiceNumber));

        List<InvoicePaymentLink> links = linkRepository.findByIdInvoiceId(invoice.getInvoiceId());

        List<UUID> paymentIds = links.stream()
            .map(link -> link.getId().getPaymentId())
            .distinct()
            .toList();

        List<Payment> payments = paymentIds.isEmpty()
            ? List.of()
            : paymentRepository.findByPaymentIdIn(paymentIds);

        InvoiceStatusResponse response = new InvoiceStatusResponse();
        response.setInvoiceId(invoice.getInvoiceId().toString());
        response.setInvoiceNumber(invoice.getInvoiceNumber());
        response.setSupplierId(invoice.getSupplierId() != null ? invoice.getSupplierId().toString() : null);
        response.setInvoiceDate(invoice.getInvoiceDate());
        response.setDueDate(invoice.getDueDate());
        response.setTotalAmount(invoice.getTotalAmount());
        response.setTaxAmount(invoice.getTaxAmount());
        response.setCurrency(invoice.getCurrency());
        response.setStatus(invoice.getStatus());

        List<InvoiceStatusResponse.PaymentSummary> paymentSummaries = new ArrayList<>();
        for (Payment payment : payments) {
            InvoiceStatusResponse.PaymentSummary summary = new InvoiceStatusResponse.PaymentSummary();
            summary.setPaymentId(payment.getPaymentId().toString());
            summary.setPaymentRef(payment.getPaymentRef());
            summary.setPaymentDate(payment.getPaymentDate());
            summary.setAmount(payment.getAmount());
            paymentSummaries.add(summary);
        }
        response.setPayments(paymentSummaries);

        List<InvoiceStatusResponse.SourceRef> sources = new ArrayList<>();
        InvoiceStatusResponse.SourceRef ref = new InvoiceStatusResponse.SourceRef();
        ref.setSystem(invoice.getSourceSystem());
        ref.setLink(null);
        sources.add(ref);
        response.setSources(sources);

        response.setDataAsOf(OffsetDateTime.now());
        return response;
    }
}

