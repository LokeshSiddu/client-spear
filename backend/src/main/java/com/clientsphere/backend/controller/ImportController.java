package com.clientsphere.backend.controller;

import com.clientsphere.backend.dto.ImportResponse;

import com.clientsphere.backend.service.CustomerImportService;
import com.clientsphere.backend.service.SaleImportService;

import org.springframework.http.ResponseEntity;
import org.springframework.http.MediaType;

import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.Map;
import java.util.List;

@RestController
@RequestMapping("/api/import")
public class ImportController {

    private final CustomerImportService customerImportService;

    private final SaleImportService saleImportService;

    public ImportController(
            CustomerImportService customerImportService,
            SaleImportService saleImportService) {

        this.customerImportService =
            customerImportService;

        this.saleImportService =
            saleImportService;
    }

    // Import customer records
    @PostMapping(
        value = "/customers",
        consumes = MediaType.MULTIPART_FORM_DATA_VALUE
    )
    public ResponseEntity<ImportResponse> importCustomers(
            @RequestParam("file") MultipartFile file) {

        ImportResponse response =
            customerImportService.importCustomers(file);

        return ResponseEntity.ok(response);
    }

    // Import historical sales records
    @PostMapping(
        value = "/sales",
        consumes = MediaType.MULTIPART_FORM_DATA_VALUE
    )
    public ResponseEntity<ImportResponse> importSales(
            @RequestParam("file") MultipartFile file) {

        ImportResponse response =
            saleImportService.importSales(file);

        return ResponseEntity.ok(response);
    }

    // Get supported file formats and limits
    @GetMapping("/formats")
    public ResponseEntity<Map<String, Object>> getFormats() {

        Map<String, Object> formats = Map.of(

            "supportedFormats",
            List.of("xlsx", "xls", "csv"),

            "maxFileSize", "10 MB",

            "maxRows", 10000,

            "maxColumns", 50,

            "importTypes",
            List.of("Customers", "Sales"),

            "dateFormat", "YYYY-MM-DD"
        );

        return ResponseEntity.ok(formats);
    }
}