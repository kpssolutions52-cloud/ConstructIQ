package com.constructiq.api.supplier;

import java.util.UUID;

final class SupplierMapper {

    private SupplierMapper() {
    }

    static SupplierSearchResponse.SupplierSummary toSummary(Supplier supplier) {
        SupplierSearchResponse.SupplierSummary summary = new SupplierSearchResponse.SupplierSummary();
        UUID id = supplier.getSupplierId();
        summary.setSupplierId(id != null ? id.toString() : null);
        summary.setErpSupplierCode(supplier.getErpSupplierCode());
        summary.setName(supplier.getName());
        summary.setContactName(supplier.getContactName());
        summary.setPhone(supplier.getPhone());
        summary.setEmail(supplier.getEmail());
        summary.setAddress(supplier.getAddress());
        summary.setPaymentTerms(supplier.getPaymentTerms());
        summary.setSourceSystem(supplier.getSourceSystem());
        return summary;
    }
}

