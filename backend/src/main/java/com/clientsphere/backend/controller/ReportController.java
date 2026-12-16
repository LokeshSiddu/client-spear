package com.clientsphere.backend.controller;

import java.io.IOException;
import java.time.LocalDate;
import java.util.Locale;

import org.springframework.web.bind.annotation.*;
import org.springframework.http.*;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.server.ResponseStatusException;

import com.lowagie.text.DocumentException;

import com.clientsphere.backend.service.ExcelReportService;
import com.clientsphere.backend.service.PdfReportService;
import com.clientsphere.backend.service.AiReportService;
import com.clientsphere.backend.service.ReportFilterService;

@RestController
@RequestMapping("/api/reports")
public class ReportController {

    private final ExcelReportService excelReportService;

    private final PdfReportService pdfReportService;

    private final AiReportService aiReportService;

    private final ReportFilterService reportFilterService;

    public ReportController(
            ExcelReportService excelReportService,
            PdfReportService pdfReportService,
            AiReportService aiReportService,
            ReportFilterService reportFilterService) {

        this.excelReportService = excelReportService;

        this.pdfReportService = pdfReportService;

        this.aiReportService = aiReportService;

        this.reportFilterService = reportFilterService;
    }

    // Validate requested file format

    private String validateFormat(String format) {

        String value = format.toLowerCase(Locale.ROOT);

        if (!value.equals("pdf")
                && !value.equals("excel")
                && !value.equals("xlsx")) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Format must be pdf or excel"
            );
        }

        return value;
    }

    // Create downloadable file response

    private ResponseEntity<byte[]> downloadFile(
            byte[] data,
            String reportName,
            String format) {

        boolean pdf = format.equals("pdf");

        String extension = pdf ? ".pdf" : ".xlsx";

        String fileName =
                "ClientSphere_"
                + reportName
                + "_"
                + LocalDate.now()
                + extension;

        MediaType contentType = pdf
                ? MediaType.APPLICATION_PDF
                : MediaType.parseMediaType(
                    "application/vnd.openxmlformats-"
                    + "officedocument.spreadsheetml.sheet"
                );

        return ResponseEntity.ok()

                .contentType(contentType)

                .header(
                    HttpHeaders.CONTENT_DISPOSITION,
                    ContentDisposition.attachment()
                        .filename(fileName)
                        .build()
                        .toString()
                )

                .cacheControl(CacheControl.noStore())

                .contentLength(data.length)

                .body(data);
    }

    // =====================================
    // 1. CUSTOMER REPORT
    // =====================================

    @GetMapping("/customers")
    public ResponseEntity<byte[]> customerReport(

            @RequestParam(defaultValue = "pdf")
            String format,

            @RequestParam(required = false)
            @DateTimeFormat(
                iso = DateTimeFormat.ISO.DATE
            )
            LocalDate startDate,

            @RequestParam(required = false)
            @DateTimeFormat(
                iso = DateTimeFormat.ISO.DATE
            )
            LocalDate endDate

    ) throws IOException, DocumentException {

        format = validateFormat(format);

        reportFilterService.validateDates(
                startDate, endDate
        );

        byte[] data;

        if (format.equals("pdf")) {

            data = pdfReportService
                    .generateCustomerReport(
                        startDate, endDate
                    );

        } else {

            data = excelReportService
                    .generateCustomerReport(
                        startDate, endDate
                    );
        }

        return downloadFile(
                data, "Customers", format
        );
    }

    // =====================================
    // 2. LEAD REPORT
    // =====================================

    @GetMapping("/leads")
    public ResponseEntity<byte[]> leadReport(

            @RequestParam(defaultValue = "pdf")
            String format,

            @RequestParam(required = false)
            @DateTimeFormat(
                iso = DateTimeFormat.ISO.DATE
            )
            LocalDate startDate,

            @RequestParam(required = false)
            @DateTimeFormat(
                iso = DateTimeFormat.ISO.DATE
            )
            LocalDate endDate

    ) throws IOException, DocumentException {

        format = validateFormat(format);

        reportFilterService.validateDates(
                startDate, endDate
        );

        byte[] data;

        if (format.equals("pdf")) {

            data = pdfReportService
                    .generateLeadReport(
                        startDate, endDate
                    );

        } else {

            data = excelReportService
                    .generateLeadReport(
                        startDate, endDate
                    );
        }

        return downloadFile(
                data, "Leads", format
        );
    }

    // =====================================
    // 3. SALES REPORT
    // =====================================

    @GetMapping("/sales")
    public ResponseEntity<byte[]> salesReport(

            @RequestParam(defaultValue = "pdf")
            String format,

            @RequestParam(required = false)
            @DateTimeFormat(
                iso = DateTimeFormat.ISO.DATE
            )
            LocalDate startDate,

            @RequestParam(required = false)
            @DateTimeFormat(
                iso = DateTimeFormat.ISO.DATE
            )
            LocalDate endDate

    ) throws IOException, DocumentException {

        format = validateFormat(format);

        reportFilterService.validateDates(
                startDate, endDate
        );

        byte[] data;

        if (format.equals("pdf")) {

            data = pdfReportService
                    .generateSalesReport(
                        startDate, endDate
                    );

        } else {

            data = excelReportService
                    .generateSalesReport(
                        startDate, endDate
                    );
        }

        return downloadFile(
                data, "Sales", format
        );
    }

    // =====================================
    // 4. REVENUE REPORT
    // Currently includes sales and summary
    // =====================================

    @GetMapping("/revenue")
    public ResponseEntity<byte[]> revenueReport(

            @RequestParam(defaultValue = "pdf")
            String format,

            @RequestParam(required = false)
            @DateTimeFormat(
                iso = DateTimeFormat.ISO.DATE
            )
            LocalDate startDate,

            @RequestParam(required = false)
            @DateTimeFormat(
                iso = DateTimeFormat.ISO.DATE
            )
            LocalDate endDate

    ) throws IOException, DocumentException {

        format = validateFormat(format);

        reportFilterService.validateDates(
                startDate, endDate
        );

        byte[] data;

        if (format.equals("pdf")) {

            data = pdfReportService
                    .generateSalesReport(
                        startDate, endDate
                    );

        } else {

            data = excelReportService
                    .generateSalesReport(
                        startDate, endDate
                    );
        }

        return downloadFile(
                data, "Revenue", format
        );
    }

    // =====================================
    // 5. CUSTOMER CHURN RISK REPORT
    // =====================================

    @GetMapping("/churn")
    public ResponseEntity<byte[]> churnReport(

            @RequestParam(defaultValue = "pdf")
            String format

    ) throws IOException, DocumentException {

        format = validateFormat(format);

        byte[] data;

        if (format.equals("pdf")) {

            data = aiReportService
                    .generateChurnPdfReport();

        } else {

            data = aiReportService
                    .generateChurnExcelReport();
        }

        return downloadFile(
                data, "Customer_Risk", format
        );
    }

    // =====================================
    // 6. AI BUSINESS INTELLIGENCE REPORT
    // =====================================

    @GetMapping("/ai")
    public ResponseEntity<byte[]> aiReport(

            @RequestParam(defaultValue = "pdf")
            String format,

            @RequestParam(defaultValue = "3")
            int months

    ) throws IOException, DocumentException {

        format = validateFormat(format);

        if (months < 1 || months > 12) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Forecast months must be between 1 and 12"
            );
        }

        byte[] data;

        if (format.equals("pdf")) {

            data = aiReportService
                    .generateAiPdfReport(months);

        } else {

            data = aiReportService
                    .generateAiExcelReport(months);
        }

        return downloadFile(
                data, "AI_Insights", format
        );
    }
}