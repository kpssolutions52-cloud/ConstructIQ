package com.constructiq.api.invoice;

public class InvoiceNotFoundException extends RuntimeException {

    public InvoiceNotFoundException(String invoiceNumber) {
        super("Invoice not found: " + invoiceNumber);
    }
}

