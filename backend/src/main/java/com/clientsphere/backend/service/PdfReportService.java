package com.clientsphere.backend.service;

import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;

import org.springframework.stereotype.Service;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.authentication.AnonymousAuthenticationToken;

import com.lowagie.text.*;
import com.lowagie.text.pdf.*;

import com.clientsphere.backend.entity.Customer;
import com.clientsphere.backend.entity.Lead;
import com.clientsphere.backend.entity.Sale;

import com.clientsphere.backend.repository.CustomerRepository;
import com.clientsphere.backend.repository.LeadRepository;
import com.clientsphere.backend.repository.SaleRepository;
import com.clientsphere.backend.repository.UserRepository;

@Service
public class PdfReportService {

    private final CustomerRepository customerRepository;

    private final LeadRepository leadRepository;

    private final SaleRepository saleRepository;

    private final UserRepository userRepository;

    private final ReportFilterService reportFilterService;

    private static final Color PRIMARY =
            new Color(49, 46, 129);

    private static final Color LIGHT =
            new Color(245, 243, 255);

    // Constructor

    public PdfReportService(
            CustomerRepository customerRepository,
            LeadRepository leadRepository,
            SaleRepository saleRepository,
            UserRepository userRepository,
            ReportFilterService reportFilterService) {

        this.customerRepository = customerRepository;

        this.leadRepository = leadRepository;

        this.saleRepository = saleRepository;

        this.userRepository = userRepository;

        this.reportFilterService = reportFilterService;
    }

    // Identify logged-in user

    private Long getCurrentOwnerId() {

        Authentication authentication =
                SecurityContextHolder
                .getContext()
                .getAuthentication();

        if (authentication == null
                || !authentication.isAuthenticated()
                || authentication instanceof
                   AnonymousAuthenticationToken) {

            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Please log in"
            );
        }

        return userRepository
                .findByEmail(authentication.getName())
                .orElseThrow(() ->
                    new ResponseStatusException(
                        HttpStatus.UNAUTHORIZED,
                        "User not found"
                    )
                ).getId();
    }

    // Handle null values

    private String safe(Object value) {

        return value == null
                ? ""
                : value.toString();
    }

    // Handle null financial values

    private BigDecimal amount(BigDecimal value) {

        return value == null
                ? BigDecimal.ZERO
                : value;
    }

    // Format financial values

    private String money(BigDecimal value) {

        return String.format(
                Locale.US,
                "INR %,.2f",
                amount(value)
        );
    }

    // Create PDF header with date filtering

    private void addHeader(
            Document document,
            String reportTitle,
            LocalDate startDate,
            LocalDate endDate)
            throws DocumentException {

        Font titleFont = new Font(
                Font.HELVETICA,
                25,
                Font.BOLD,
                PRIMARY
        );

        Font subtitleFont = new Font(
                Font.HELVETICA,
                11,
                Font.NORMAL,
                Color.GRAY
        );

        Font reportFont = new Font(
                Font.HELVETICA,
                18,
                Font.BOLD,
                PRIMARY
        );

        Paragraph title = new Paragraph(
                "CLIENT SPHERE",
                titleFont
        );

        title.setAlignment(Element.ALIGN_CENTER);

        document.add(title);

        Paragraph subtitle = new Paragraph(
                "CUSTOMER RELATIONSHIP MANAGEMENT SYSTEM",
                subtitleFont
        );

        subtitle.setAlignment(Element.ALIGN_CENTER);

        document.add(subtitle);

        document.add(new Paragraph(" "));

        Paragraph report = new Paragraph(
                reportTitle,
                reportFont
        );

        report.setAlignment(Element.ALIGN_CENTER);

        document.add(report);

        String generatedAt =
                LocalDateTime.now().format(
                    DateTimeFormatter.ofPattern(
                        "dd-MM-yyyy HH:mm"
                    )
                );

        document.add(new Paragraph(
                "Generated: " + generatedAt,
                subtitleFont
        ));

        String reportingPeriod =
                reportFilterService.getPeriodLabel(
                        startDate,
                        endDate
                );

        document.add(new Paragraph(
                "Reporting period: " + reportingPeriod,
                subtitleFont
        ));

        document.add(new Paragraph(" "));
    }

    // Create professional PDF tables

    private PdfPTable createTable(
            String[] headers) {

        PdfPTable table =
                new PdfPTable(headers.length);

        table.setWidthPercentage(100);

        table.setSpacingBefore(10);

        table.setSpacingAfter(10);

        table.setHeaderRows(1);

        Font font = new Font(
                Font.HELVETICA,
                10,
                Font.BOLD,
                Color.WHITE
        );

        for (String header : headers) {

            PdfPCell cell = new PdfPCell(
                    new Phrase(header, font)
            );

            cell.setBackgroundColor(PRIMARY);

            cell.setPadding(9);

            cell.setHorizontalAlignment(
                    Element.ALIGN_CENTER
            );

            table.addCell(cell);
        }

        return table;
    }

    // Add data to PDF table

    private void addRow(
            PdfPTable table,
            int rowNumber,
            String... values) {

        Font font = new Font(
                Font.HELVETICA,
                9,
                Font.NORMAL,
                Color.DARK_GRAY
        );

        for (String value : values) {

            PdfPCell cell = new PdfPCell(
                    new Phrase(
                            safe(value),
                            font
                    )
            );

            cell.setPadding(8);

            cell.setBorderColor(
                    new Color(220, 220, 220)
            );

            if (rowNumber % 2 == 0) {

                cell.setBackgroundColor(LIGHT);
            }

            table.addCell(cell);
        }
    }

    // Create PDF footer

    private void addFooter(Document document)
            throws DocumentException {

        document.add(new Paragraph(" "));

        Font footerFont = new Font(
                Font.HELVETICA,
                9,
                Font.ITALIC,
                Color.GRAY
        );

        Paragraph footer = new Paragraph(
                "Generated by Client Sphere CRM | Confidential",
                footerFont
        );

        footer.setAlignment(Element.ALIGN_CENTER);

        document.add(footer);
    }

    // PDF content interface

    @FunctionalInterface
    private interface PdfContent {

        void write(Document document)
                throws DocumentException;
    }

    // Common PDF generation method

    private byte[] generatePdf(
            String title,
            LocalDate startDate,
            LocalDate endDate,
            PdfContent content)
            throws DocumentException {

        reportFilterService.validateDates(
                startDate,
                endDate
        );

        ByteArrayOutputStream output =
                new ByteArrayOutputStream();

        Document document = new Document(
                PageSize.A4.rotate(),
                30, 30, 30, 30
        );

        PdfWriter.getInstance(document, output);

        try {

            document.open();

            addHeader(
                    document,
                    title,
                    startDate,
                    endDate
            );

            content.write(document);

            addFooter(document);

        } finally {

            document.close();
        }

        return output.toByteArray();
    }

    // =====================================
    // 1. CUSTOMER PDF REPORT
    // =====================================

    public byte[] generateCustomerReport(
            LocalDate startDate,
            LocalDate endDate)
            throws DocumentException {

        Long ownerId = getCurrentOwnerId();

        List<Customer> customers =
                reportFilterService.filterCustomers(
                    customerRepository
                        .findByOwnerIdOrderByCreatedAtDesc(
                                ownerId
                        ),
                    startDate,
                    endDate
                );

        return generatePdf(
                "Customer Report",
                startDate,
                endDate,
                document -> {

            document.add(new Paragraph(
                    "Total Customers: " + customers.size()
            ));

            PdfPTable table = createTable(
                    new String[] {
                        "ID",
                        "Full Name",
                        "Email",
                        "Phone",
                        "Company",
                        "Status"
                    }
            );

            int index = 0;

            for (Customer customer : customers) {

                addRow(
                        table,
                        index++,
                        safe(customer.getId()),
                        safe(customer.getFullName()),
                        safe(customer.getEmail()),
                        safe(customer.getPhone()),
                        safe(customer.getCompany()),
                        safe(customer.getStatus())
                );
            }

            if (customers.isEmpty()) {

                document.add(new Paragraph(
                        "No customer records available "
                        + "for the selected period."
                ));

            } else {

                document.add(table);
            }
        });
    }

    // =====================================
    // 2. LEAD PDF REPORT
    // =====================================

    public byte[] generateLeadReport(
            LocalDate startDate,
            LocalDate endDate)
            throws DocumentException {

        Long ownerId = getCurrentOwnerId();

        List<Lead> leads =
                reportFilterService.filterLeads(
                    leadRepository
                        .findByOwnerIdOrderByCreatedAtDesc(
                                ownerId
                        ),
                    startDate,
                    endDate
                );

        return generatePdf(
                "Lead Management Report",
                startDate,
                endDate,
                document -> {

            document.add(new Paragraph(
                    "Total Leads: " + leads.size()
            ));

            PdfPTable table = createTable(
                    new String[] {
                        "ID",
                        "Full Name",
                        "Company",
                        "Source",
                        "Status",
                        "Priority",
                        "Expected Value"
                    }
            );

            int index = 0;

            for (Lead lead : leads) {

                addRow(
                        table,
                        index++,
                        safe(lead.getId()),
                        safe(lead.getFullName()),
                        safe(lead.getCompany()),
                        safe(lead.getSource()),
                        safe(lead.getStatus()),
                        safe(lead.getPriority()),
                        money(lead.getExpectedValue())
                );
            }

            if (leads.isEmpty()) {

                document.add(new Paragraph(
                        "No lead records available "
                        + "for the selected period."
                ));

            } else {

                document.add(table);
            }
        });
    }

    // =====================================
    // 3. SALES PDF REPORT
    // =====================================

    public byte[] generateSalesReport(
            LocalDate startDate,
            LocalDate endDate)
            throws DocumentException {

        Long ownerId = getCurrentOwnerId();

        List<Sale> sales =
                reportFilterService.filterSales(
                    saleRepository
                        .findByOwnerIdOrderBySaleDateDesc(
                                ownerId
                        ),
                    startDate,
                    endDate
                );

        return generatePdf(
                "Business Sales Report",
                startDate,
                endDate,
                document -> {

            BigDecimal totalRevenue =
                    BigDecimal.ZERO;

            BigDecimal totalPaid =
                    BigDecimal.ZERO;

            BigDecimal totalPending =
                    BigDecimal.ZERO;

            for (Sale sale : sales) {

                totalRevenue = totalRevenue.add(
                        amount(sale.getTotalAmount())
                );

                totalPaid = totalPaid.add(
                        amount(sale.getPaidAmount())
                );

                totalPending = totalPending.add(
                        amount(sale.getPendingAmount())
                );
            }

            // Financial summary

            PdfPTable summary = createTable(
                    new String[] {
                        "Total Revenue",
                        "Received Payments",
                        "Pending Payments",
                        "Transactions"
                    }
            );

            addRow(
                    summary,
                    0,
                    money(totalRevenue),
                    money(totalPaid),
                    money(totalPending),
                    String.valueOf(sales.size())
            );

            document.add(summary);

            document.add(new Paragraph(
                    "Sales Transaction Details",
                    new Font(
                            Font.HELVETICA,
                            14,
                            Font.BOLD,
                            PRIMARY
                    )
            ));

            PdfPTable table = createTable(
                    new String[] {
                        "Sale ID",
                        "Customer ID",
                        "Product",
                        "Quantity",
                        "Revenue",
                        "Paid",
                        "Pending",
                        "Status",
                        "Date"
                    }
            );

            int index = 0;

            for (Sale sale : sales) {

                addRow(
                        table,
                        index++,
                        safe(sale.getId()),
                        safe(sale.getCustomerId()),
                        safe(sale.getProductName()),
                        safe(sale.getQuantity()),
                        money(sale.getTotalAmount()),
                        money(sale.getPaidAmount()),
                        money(sale.getPendingAmount()),
                        safe(sale.getPaymentStatus()),
                        safe(sale.getSaleDate())
                );
            }

            if (sales.isEmpty()) {

                document.add(new Paragraph(
                        "No sales records available "
                        + "for the selected period."
                ));

            } else {

                document.add(table);
            }
        });
    }

    // =====================================
    // ALL RECORDS REPORT METHODS
    // =====================================

    public byte[] generateCustomerReport()
            throws DocumentException {

        return generateCustomerReport(null, null);
    }

    public byte[] generateLeadReport()
            throws DocumentException {

        return generateLeadReport(null, null);
    }

    public byte[] generateSalesReport()
            throws DocumentException {

        return generateSalesReport(null, null);
    }
}