package com.constructiq.api.invoice;

import jakarta.persistence.Column;
import jakarta.persistence.EmbeddedId;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

import java.math.BigDecimal;

@Entity
@Table(name = "invoice_payment_link")
public class InvoicePaymentLink {

    @EmbeddedId
    private InvoicePaymentLinkId id;

    @Column(name = "amount_applied", nullable = false)
    private BigDecimal amountApplied;

    public InvoicePaymentLinkId getId() {
        return id;
    }

    public void setId(InvoicePaymentLinkId id) {
        this.id = id;
    }

    public BigDecimal getAmountApplied() {
        return amountApplied;
    }

    public void setAmountApplied(BigDecimal amountApplied) {
        this.amountApplied = amountApplied;
    }
}

