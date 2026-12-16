package com.clientsphere.backend.service;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.math.BigDecimal;
import java.util.List;
import java.time.LocalDate;

import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;




import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.authentication.AnonymousAuthenticationToken;

import com.clientsphere.backend.entity.Customer;
import com.clientsphere.backend.entity.Lead;
import com.clientsphere.backend.entity.Sale;

import com.clientsphere.backend.repository.CustomerRepository;
import com.clientsphere.backend.repository.LeadRepository;
import com.clientsphere.backend.repository.SaleRepository;
import com.clientsphere.backend.repository.UserRepository;

@Service
public class ExcelReportService {

    private final CustomerRepository customerRepository;

    private final LeadRepository leadRepository;

    private final SaleRepository saleRepository;

    private final UserRepository userRepository;
    
    @Autowired
    private ReportFilterService reportFilterService;

    public ExcelReportService(
            CustomerRepository customerRepository,
            LeadRepository leadRepository,
            SaleRepository saleRepository,
            UserRepository userRepository) {

        this.customerRepository = customerRepository;

        this.leadRepository = leadRepository;

        this.saleRepository = saleRepository;

        this.userRepository = userRepository;
    }

    // Identify the logged-in user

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

    // Create professional header style

    private CellStyle createHeaderStyle(
            Workbook workbook) {

        CellStyle style = workbook.createCellStyle();

        style.setFillForegroundColor(
                IndexedColors.DARK_GREEN.getIndex()
        );

        style.setFillPattern(
                FillPatternType.SOLID_FOREGROUND
        );

        Font font = workbook.createFont();

        font.setBold(true);

        font.setColor(
                IndexedColors.WHITE.getIndex()
        );

        style.setFont(font);

        style.setAlignment(
                HorizontalAlignment.CENTER
        );

        return style;
    }

    // Create currency style

    private CellStyle createMoneyStyle(
            Workbook workbook) {

        CellStyle style = workbook.createCellStyle();

        DataFormat format = workbook.createDataFormat();

        style.setDataFormat(
                format.getFormat("#,##0.00")
        );

        return style;
    }

    // Create column headers

    private void createHeaders(
            Sheet sheet,
            String[] headers,
            CellStyle style) {

        Row row = sheet.createRow(0);

        row.setHeightInPoints(25);

        for (int i = 0; i < headers.length; i++) {

            Cell cell = row.createCell(i);

            cell.setCellValue(headers[i]);

            cell.setCellStyle(style);
        }

        sheet.createFreezePane(0, 1);
    }

    // Convert null values safely

    private String safe(Object value) {

        return value == null
                ? ""
                : value.toString();
    }

    // Write currency values

    private void writeMoney(
            Row row,
            int column,
            BigDecimal value,
            CellStyle style) {

        Cell cell = row.createCell(column);

        cell.setCellValue(
                value == null
                        ? 0
                        : value.doubleValue()
        );

        cell.setCellStyle(style);
    }

    // Resize columns

    private void resizeColumns(
            Sheet sheet,
            int columns) {

        for (int i = 0; i < columns; i++) {

            sheet.autoSizeColumn(i);

            sheet.setColumnWidth(
                    i,
                    Math.min(
                        sheet.getColumnWidth(i) + 512,
                        15000
                    )
            );
        }
    }

    // Convert workbook to downloadable bytes

    private byte[] exportWorkbook(
            Workbook workbook) throws IOException {

        try (ByteArrayOutputStream output =
                     new ByteArrayOutputStream()) {

            workbook.write(output);

            return output.toByteArray();
        }
    }

    // 1. CUSTOMER EXCEL REPORT

    public byte[] generateCustomerReport(
    		LocalDate startDate,
            LocalDate endDate)
            throws IOException {
    

        Long ownerId = getCurrentOwnerId();

        List<Customer> customers =
                customerRepository
                .findByOwnerIdOrderByCreatedAtDesc(
                        ownerId
                );
        customers = reportFilterService.filterCustomers(
                customers,
                startDate,
                endDate
        );

        try (Workbook workbook = new XSSFWorkbook()) {

            Sheet sheet =
                    workbook.createSheet("Customers");

            String[] headers = {

                "Customer ID",
                "Full Name",
                "Email",
                "Phone",
                "Company",
                "Address",
                "Status",
                "Created At"

            };

            createHeaders(
                    sheet,
                    headers,
                    createHeaderStyle(workbook)
            );

            int rowNumber = 1;

            for (Customer customer : customers) {

                Row row =
                        sheet.createRow(rowNumber++);

                row.createCell(0).setCellValue(
                        safe(customer.getId())
                );

                row.createCell(1).setCellValue(
                        safe(customer.getFullName())
                );

                row.createCell(2).setCellValue(
                        safe(customer.getEmail())
                );

                row.createCell(3).setCellValue(
                        safe(customer.getPhone())
                );

                row.createCell(4).setCellValue(
                        safe(customer.getCompany())
                );

                row.createCell(5).setCellValue(
                        safe(customer.getAddress())
                );

                row.createCell(6).setCellValue(
                        safe(customer.getStatus())
                );

                row.createCell(7).setCellValue(
                        safe(customer.getCreatedAt())
                );
            }

            resizeColumns(sheet, headers.length);

            return exportWorkbook(workbook);
        }
    }

    // 2. LEAD EXCEL REPORT

    public byte[] generateLeadReport(
            LocalDate startDate,
            LocalDate endDate) throws IOException {

        Long ownerId = getCurrentOwnerId();

        List<Lead> leads =
                leadRepository
                .findByOwnerIdOrderByCreatedAtDesc(
                        ownerId
                );
        
        leads = reportFilterService.filterLeads(
                leads,
                startDate,
                endDate
        );

        try (Workbook workbook = new XSSFWorkbook()) {

            Sheet sheet =
                    workbook.createSheet("Leads");

            CellStyle moneyStyle =
                    createMoneyStyle(workbook);

            String[] headers = {

                "Lead ID",
                "Full Name",
                "Email",
                "Phone",
                "Company",
                "Source",
                "Status",
                "Priority",
                "Expected Value (INR)"

            };

            createHeaders(
                    sheet,
                    headers,
                    createHeaderStyle(workbook)
            );

            int rowNumber = 1;

            for (Lead lead : leads) {

                Row row =
                        sheet.createRow(rowNumber++);

                row.createCell(0).setCellValue(
                        safe(lead.getId())
                );

                row.createCell(1).setCellValue(
                        safe(lead.getFullName())
                );

                row.createCell(2).setCellValue(
                        safe(lead.getEmail())
                );

                row.createCell(3).setCellValue(
                        safe(lead.getPhone())
                );

                row.createCell(4).setCellValue(
                        safe(lead.getCompany())
                );

                row.createCell(5).setCellValue(
                        safe(lead.getSource())
                );

                row.createCell(6).setCellValue(
                        safe(lead.getStatus())
                );

                row.createCell(7).setCellValue(
                        safe(lead.getPriority())
                );

                writeMoney(
                        row,
                        8,
                        lead.getExpectedValue(),
                        moneyStyle
                );
            }

            resizeColumns(sheet, headers.length);

            return exportWorkbook(workbook);
        }
    }

    // 3. SALES EXCEL REPORT

    public byte[] generateSalesReport(
            LocalDate startDate,
            LocalDate endDate) throws IOException {

        Long ownerId = getCurrentOwnerId();

        List<Sale> sales =
        		reportFilterService.filterSales(
                saleRepository
                .findByOwnerIdOrderBySaleDateDesc(ownerId),
                startDate,
                endDate
                );
        
        sales = reportFilterService.filterSales(
                sales,
                startDate,
                endDate
        );          

        try (Workbook workbook = new XSSFWorkbook()) {

            Sheet sheet =
                    workbook.createSheet("Sales");

            CellStyle headerStyle =
                    createHeaderStyle(workbook);

            CellStyle moneyStyle =
                    createMoneyStyle(workbook);

            String[] headers = {

                "Sale ID",
                "Customer ID",
                "Product",
                "Category",
                "Quantity",
                "Unit Price (INR)",
                "Discount (INR)",
                "Total Amount (INR)",
                "Paid Amount (INR)",
                "Pending Amount (INR)",
                "Payment Status",
                "Payment Method",
                "Sale Date"

            };

            createHeaders(
                    sheet,
                    headers,
                    headerStyle
            );

            BigDecimal totalRevenue =
                    BigDecimal.ZERO;

            BigDecimal totalPaid =
                    BigDecimal.ZERO;

            BigDecimal totalPending =
                    BigDecimal.ZERO;

            int rowNumber = 1;

            for (Sale sale : sales) {

                Row row =
                        sheet.createRow(rowNumber++);

                row.createCell(0).setCellValue(
                        safe(sale.getId())
                );

                row.createCell(1).setCellValue(
                        safe(sale.getCustomerId())
                );

                row.createCell(2).setCellValue(
                        safe(sale.getProductName())
                );

                row.createCell(3).setCellValue(
                        safe(sale.getCategory())
                );

                row.createCell(4).setCellValue(
                        sale.getQuantity()
                );

                writeMoney(
                        row, 5,
                        sale.getUnitPrice(),
                        moneyStyle
                );

                writeMoney(
                        row, 6,
                        sale.getDiscount(),
                        moneyStyle
                );

                writeMoney(
                        row, 7,
                        sale.getTotalAmount(),
                        moneyStyle
                );

                writeMoney(
                        row, 8,
                        sale.getPaidAmount(),
                        moneyStyle
                );

                writeMoney(
                        row, 9,
                        sale.getPendingAmount(),
                        moneyStyle
                );

                row.createCell(10).setCellValue(
                        safe(sale.getPaymentStatus())
                );

                row.createCell(11).setCellValue(
                        safe(sale.getPaymentMethod())
                );

                row.createCell(12).setCellValue(
                        safe(sale.getSaleDate())
                );

                totalRevenue = totalRevenue.add(
                        sale.getTotalAmount()
                );

                totalPaid = totalPaid.add(
                        sale.getPaidAmount()
                );

                totalPending = totalPending.add(
                        sale.getPendingAmount()
                );
            }

            // Create summary worksheet

            Sheet summary =
                    workbook.createSheet("Summary");

            createHeaders(
                    summary,
                    new String[]{"Metric", "Value"},
                    headerStyle
            );

            Row revenue = summary.createRow(1);

            revenue.createCell(0).setCellValue(
                    "Total Revenue (INR)"
            );

            writeMoney(
                    revenue, 1,
                    totalRevenue,
                    moneyStyle
            );

            Row paid = summary.createRow(2);

            paid.createCell(0).setCellValue(
                    "Received Payments (INR)"
            );

            writeMoney(
                    paid, 1,
                    totalPaid,
                    moneyStyle
            );

            Row pending = summary.createRow(3);

            pending.createCell(0).setCellValue(
                    "Pending Payments (INR)"
            );

            writeMoney(
                    pending, 1,
                    totalPending,
                    moneyStyle
            );

            Row transactions = summary.createRow(4);

            transactions.createCell(0).setCellValue(
                    "Total Transactions"
            );

            transactions.createCell(1).setCellValue(
                    sales.size()
            );

            resizeColumns(sheet, headers.length);
            
            Row period = summary.createRow(5);

            period.createCell(0).setCellValue(
                    "Reporting Period"
            );

            period.createCell(1).setCellValue(
                    reportFilterService.getPeriodLabel(
                            startDate,
                            endDate
                    )
            );

            resizeColumns(summary, 2);

            return exportWorkbook(workbook);
        }
    }
}