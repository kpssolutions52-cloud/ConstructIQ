package com.constructiq.api.supplier;

import java.util.List;

public class SupplierSearchResponse {

    private List<SupplierSummary> results;

    public SupplierSearchResponse(List<SupplierSummary> results) {
        this.results = results;
    }

    public List<SupplierSummary> getResults() {
        return results;
    }

    public void setResults(List<SupplierSummary> results) {
        this.results = results;
    }

    public static class SupplierSummary {
        private String supplierId;
        private String erpSupplierCode;
        private String name;
        private String contactName;
        private String phone;
        private String email;
        private String address;
        private String paymentTerms;
        private String sourceSystem;

        public String getSupplierId() {
            return supplierId;
        }

        public void setSupplierId(String supplierId) {
            this.supplierId = supplierId;
        }

        public String getErpSupplierCode() {
            return erpSupplierCode;
        }

        public void setErpSupplierCode(String erpSupplierCode) {
            this.erpSupplierCode = erpSupplierCode;
        }

        public String getName() {
            return name;
        }

        public void setName(String name) {
            this.name = name;
        }

        public String getContactName() {
            return contactName;
        }

        public void setContactName(String contactName) {
            this.contactName = contactName;
        }

        public String getPhone() {
            return phone;
        }

        public void setPhone(String phone) {
            this.phone = phone;
        }

        public String getEmail() {
            return email;
        }

        public void setEmail(String email) {
            this.email = email;
        }

        public String getAddress() {
            return address;
        }

        public void setAddress(String address) {
            this.address = address;
        }

        public String getPaymentTerms() {
            return paymentTerms;
        }

        public void setPaymentTerms(String paymentTerms) {
            this.paymentTerms = paymentTerms;
        }

        public String getSourceSystem() {
            return sourceSystem;
        }

        public void setSourceSystem(String sourceSystem) {
            this.sourceSystem = sourceSystem;
        }
    }
}

