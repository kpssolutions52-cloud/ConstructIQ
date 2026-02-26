package com.constructiq.api.invoice;

import jakarta.validation.constraints.NotBlank;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/invoices")
@Validated
public class InvoiceController {

    private final InvoiceService invoiceService;

    public InvoiceController(InvoiceService invoiceService) {
        this.invoiceService = invoiceService;
    }

    @GetMapping("/{invoiceNumber}/status")
    public ResponseEntity<InvoiceStatusResponse> getInvoiceStatus(
        @PathVariable("invoiceNumber") @NotBlank String invoiceNumber
    ) {
        InvoiceStatusResponse response = invoiceService.getInvoiceStatus(invoiceNumber);
        return ResponseEntity.ok(response);
    }
}

