package com.constructiq.api.supplier;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/suppliers")
@Validated
public class SupplierController {

    private final SupplierService supplierService;

    public SupplierController(SupplierService supplierService) {
        this.supplierService = supplierService;
    }

    @GetMapping("/search")
    public ResponseEntity<SupplierSearchResponse> searchSuppliers(
        @RequestParam("q") @NotBlank String query,
        @RequestParam(name = "limit", defaultValue = "20") @Min(1) @Max(100) int limit
    ) {
        SupplierSearchResponse response = supplierService.searchSuppliers(query, limit);
        return ResponseEntity.ok(response);
    }
}

