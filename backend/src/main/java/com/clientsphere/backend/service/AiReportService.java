package com.clientsphere.backend.service;

import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Service;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;

import com.lowagie.text.Document;
import com.lowagie.text.DocumentException;
import com.lowagie.text.Element;
import com.lowagie.text.PageSize;
import com.lowagie.text.Paragraph;
import com.lowagie.text.Phrase;

import com.lowagie.text.pdf.PdfWriter;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfPCell;

@Service
public class AiReportService {

    private final AiIntegrationService aiIntegrationService;

    private static final Color PRIMARY =
            new Color(49, 46, 129);

    public AiReportService(
            AiIntegrationService aiIntegrationService) {

        this.aiIntegrationService = aiIntegrationService;
    }

    // Common report structure

    private record ReportSection(
            String title,
            String[] headers,
            List<List<Object>> rows) {
    }

    // Convert AI response to Map

    private Map<?, ?> asMap(Object value) {

        if (value instanceof Map<?, ?> map) {
            return map;
        }

        throw new ResponseStatusException(
                HttpStatus.BAD_GATEWAY,
                "Invalid AI service response"
        );
    }

    // Read list from AI response

    private List<?> asList(Object value) {

        if (value instanceof List<?> list) {
            return list;
        }

        return List.of();
    }

    // Convert null values safely

    private Object safe(Object value) {

        return value == null
                ? "N/A"
                : value;
    }

    // Convert value to text

    private String text(Object value) {

        return String.valueOf(safe(value));
    }

    // Convert AI records into report rows

    private List<List<Object>> createRows(
            Object records,
            String... fields) {

        List<List<Object>> rows =
                new ArrayList<>();

        for (Object item : asList(records)) {

            Map<?, ?> record = asMap(item);

            List<Object> row =
                    new ArrayList<>();

            for (String field : fields) {

                row.add(safe(record.get(field)));
            }

            rows.add(row);
        }

        return rows;
    }

    // Add summary information

    private void addMetric(
            List<List<Object>> rows,
            String name,
            Object value) {

        rows.add(List.of(name, safe(value)));
    }

    // Collect AI report data

    private List<ReportSection> collectReportData(
            int months,
            boolean churnOnly) {

        if (months < 1 || months > 12) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Forecast months must be between 1 and 12"
            );
        }

        List<ReportSection> sections =
                new ArrayList<>();

        // 1. Customer churn risk

        Map<?, ?> churn = asMap(
                aiIntegrationService.predictChurn()
        );

        List<List<Object>> churnSummary =
                new ArrayList<>();

        addMetric(churnSummary,
                "Total Customers",
                churn.get("totalCustomers"));

        addMetric(churnSummary,
                "High Risk Customers",
                churn.get("highRiskCustomers"));

        addMetric(churnSummary,
                "Medium Risk Customers",
                churn.get("mediumRiskCustomers"));

        addMetric(churnSummary,
                "Low Risk Customers",
                churn.get("lowRiskCustomers"));

        addMetric(churnSummary,
                "Risk Model",
                churn.get("model"));

        sections.add(new ReportSection(
                "Customer Risk Summary",
                new String[]{"Metric", "Value"},
                churnSummary
        ));

        sections.add(new ReportSection(
                "Customer Churn Risk",
                new String[]{
                    "Customer ID",
                    "Recency Days",
                    "Total Purchases",
                    "Purchase Value (INR)",
                    "Risk Score",
                    "Risk Level",
                    "Recommendation"
                },
                createRows(
                    churn.get("customers"),
                    "customerId",
                    "recencyDays",
                    "totalPurchases",
                    "totalPurchaseValue",
                    "riskScore",
                    "riskLevel",
                    "recommendation"
                )
        ));

        addWarnings(sections, "Churn", churn);

        if (churnOnly) {
            return sections;
        }

        // 2. Sales forecasting

        try {

            Map<?, ?> forecast = asMap(
                    aiIntegrationService
                        .forecastSales(months)
            );

            List<List<Object>> forecastSummary =
                    new ArrayList<>();

            addMetric(forecastSummary,
                    "Forecast Model",
                    forecast.get("model"));

            addMetric(forecastSummary,
                    "Historical Months",
                    forecast.get("historicalMonths"));

            addMetric(forecastSummary,
                    "Forecast Months",
                    forecast.get("forecastMonths"));

            addMetric(forecastSummary,
                    "Total Predicted Revenue (INR)",
                    forecast.get("totalPredictedRevenue"));

            if (forecast.get("evaluation")
                    instanceof Map<?, ?> evaluation) {

                addMetric(forecastSummary,
                        "Linear Regression MAE",
                        evaluation.get("linearRegressionMAE"));

                addMetric(forecastSummary,
                        "Baseline MAE",
                        evaluation.get("baselineMAE"));
            }

            sections.add(new ReportSection(
                    "Sales Forecast Summary",
                    new String[]{"Metric", "Value"},
                    forecastSummary
            ));

            sections.add(new ReportSection(
                    "Sales Forecast",
                    new String[]{
                        "Month",
                        "Predicted Revenue (INR)"
                    },
                    createRows(
                        forecast.get("forecast"),
                        "month",
                        "predictedRevenue"
                    )
            ));

            addWarnings(sections, "Forecast", forecast);

        } catch (ResponseStatusException exception) {

            if (exception.getStatusCode().value() != 400) {
                throw exception;
            }

            sections.add(new ReportSection(
                    "Sales Forecast Unavailable",
                    new String[]{"Status"},
                    List.of(List.of(
                        safe(exception.getReason())
                    ))
            ));
        }

        // 3. Product demand prediction

        Map<?, ?> demand = asMap(
                aiIntegrationService.predictDemand(months)
        );

        List<List<Object>> demandSummary =
                new ArrayList<>();

        addMetric(demandSummary,
                "Total Products",
                demand.get("totalProducts"));

        addMetric(demandSummary,
                "Predicted Products",
                demand.get("predictedProducts"));

        addMetric(demandSummary,
                "Skipped Products",
                demand.get("skippedProductsCount"));

        addMetric(demandSummary,
                "Total Predicted Units",
                demand.get("totalPredictedUnits"));

        sections.add(new ReportSection(
                "Demand Summary",
                new String[]{"Metric", "Value"},
                demandSummary
        ));

        sections.add(new ReportSection(
                "Product Demand",
                new String[]{
                    "Product",
                    "Next Forecast Month Units",
                    "Total Predicted Units",
                    "Demand Growth (%)",
                    "Trend",
                    "Recommendation"
                },
                createRows(
                    demand.get("products"),
                    "productName",
                    "nextMonthDemand",
                    "totalPredictedDemand",
                    "demandGrowth",
                    "demandTrend",
                    "recommendation"
                )
        ));

        sections.add(new ReportSection(
                "Skipped Products",
                new String[]{"Product", "Reason"},
                createRows(
                    demand.get("skippedProducts"),
                    "productName",
                    "reason"
                )
        ));

        addWarnings(sections, "Demand", demand);

        // 4. Business recommendations

        Map<?, ?> recommendations = asMap(
                aiIntegrationService.getRecommendations()
        );

        sections.add(new ReportSection(
                "Business Recommendations",
                new String[]{
                    "Category",
                    "Priority",
                    "Title",
                    "Description",
                    "Suggested Action"
                },
                createRows(
                    recommendations.get("recommendations"),
                    "category",
                    "priority",
                    "title",
                    "description",
                    "action"
                )
        ));

        addWarnings(
                sections,
                "Recommendations",
                recommendations
        );

        return sections;
    }

    // Include AI warnings in reports

    private void addWarnings(
            List<ReportSection> sections,
            String name,
            Map<?, ?> response) {

        List<List<Object>> rows =
                new ArrayList<>();

        for (Object warning :
                asList(response.get("warnings"))) {

            rows.add(List.of(text(warning)));
        }

        if (!rows.isEmpty()) {

            sections.add(new ReportSection(
                    name + " Warnings",
                    new String[]{"Warning"},
                    rows
            ));
        }
    }

    // =====================================
    // EXCEL REPORT GENERATION
    // =====================================

    private byte[] generateExcel(
            int months,
            boolean churnOnly)
            throws IOException {

        List<ReportSection> sections =
                collectReportData(months, churnOnly);

        try (
            Workbook workbook = new XSSFWorkbook();
            ByteArrayOutputStream output =
                    new ByteArrayOutputStream()
        ) {

            CellStyle headerStyle =
                    workbook.createCellStyle();

            headerStyle.setFillForegroundColor(
                    IndexedColors.DARK_BLUE.getIndex()
            );

            headerStyle.setFillPattern(
                    FillPatternType.SOLID_FOREGROUND
            );

            org.apache.poi.ss.usermodel.Font font =
                    workbook.createFont();

            font.setBold(true);

            font.setColor(
                    IndexedColors.WHITE.getIndex()
            );

            headerStyle.setFont(font);

            CellStyle numberStyle =
                    workbook.createCellStyle();

            numberStyle.setDataFormat(
                    workbook.createDataFormat()
                            .getFormat("#,##0.##")
            );

            CellStyle wrapStyle =
                    workbook.createCellStyle();

            wrapStyle.setWrapText(true);

            // Information worksheet

            Sheet information =
                    workbook.createSheet("Information");

            information.createRow(0)
                    .createCell(0)
                    .setCellValue("CLIENT SPHERE");

            information.createRow(1)
                    .createCell(0)
                    .setCellValue(
                        churnOnly
                            ? "Customer Risk Report"
                            : "AI Business Intelligence Report"
                    );

            information.createRow(2)
                    .createCell(0)
                    .setCellValue(
                        "Generated: " + LocalDateTime.now()
                    );

            information.createRow(3)
                    .createCell(0)
                    .setCellValue(
                        "Data source: All available sales history"
                    );

            information.createRow(4)
                    .createCell(0)
                    .setCellValue(
                        "Forecast months: " + months
                    );

            information.createRow(5)
                    .createCell(0)
                    .setCellValue(
                        "Predictions are estimates, not guarantees."
                    );

            information.createRow(6)
                    .createCell(0)
                    .setCellValue(
                        "Churn scores are rule-based, not probabilities."
                    );

            information.setColumnWidth(0, 18000);

            // Create report worksheets

            for (ReportSection section : sections) {

                Sheet sheet = workbook.createSheet(
                        section.title()
                );

                Row header = sheet.createRow(0);

                for (int i = 0;
                        i < section.headers().length;
                        i++) {

                    Cell cell = header.createCell(i);

                    cell.setCellValue(
                            section.headers()[i]
                    );

                    cell.setCellStyle(headerStyle);
                }

                int rowIndex = 1;

                for (List<Object> values :
                        section.rows()) {

                    Row row =
                            sheet.createRow(rowIndex++);

                    for (int i = 0;
                            i < values.size();
                            i++) {

                        Cell cell = row.createCell(i);

                        Object value = values.get(i);

                        if (value instanceof Number number) {

                            cell.setCellValue(
                                    number.doubleValue()
                            );

                            cell.setCellStyle(numberStyle);

                        } else {

                            cell.setCellValue(text(value));

                            cell.setCellStyle(wrapStyle);
                        }
                    }
                }

                sheet.createFreezePane(0, 1);

                for (int i = 0;
                        i < section.headers().length;
                        i++) {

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

            workbook.write(output);

            return output.toByteArray();
        }
    }

    // =====================================
    // PDF REPORT GENERATION
    // =====================================

    private byte[] generatePdf(
            int months,
            boolean churnOnly)
            throws DocumentException {

        List<ReportSection> sections =
                collectReportData(months, churnOnly);

        ByteArrayOutputStream output =
                new ByteArrayOutputStream();

        Document document = new Document(
                PageSize.A4.rotate(),
                30, 30, 30, 30
        );

        PdfWriter.getInstance(document, output);

        try {

            document.open();

            com.lowagie.text.Font titleFont =
                    new com.lowagie.text.Font(
                        com.lowagie.text.Font.HELVETICA,
                        24,
                        com.lowagie.text.Font.BOLD,
                        PRIMARY
                    );

            com.lowagie.text.Font headingFont =
                    new com.lowagie.text.Font(
                        com.lowagie.text.Font.HELVETICA,
                        14,
                        com.lowagie.text.Font.BOLD,
                        PRIMARY
                    );

            com.lowagie.text.Font headerFont =
                    new com.lowagie.text.Font(
                        com.lowagie.text.Font.HELVETICA,
                        10,
                        com.lowagie.text.Font.BOLD,
                        Color.WHITE
                    );

            com.lowagie.text.Font bodyFont =
                    new com.lowagie.text.Font(
                        com.lowagie.text.Font.HELVETICA,
                        9
                    );

            Paragraph title = new Paragraph(
                    "CLIENT SPHERE",
                    titleFont
            );

            title.setAlignment(Element.ALIGN_CENTER);

            document.add(title);

            Paragraph subtitle = new Paragraph(
                    churnOnly
                        ? "Customer Risk Report"
                        : "AI Business Intelligence Report",
                    headingFont
            );

            subtitle.setAlignment(Element.ALIGN_CENTER);

            document.add(subtitle);

            document.add(new Paragraph(
                    "Generated: " + LocalDateTime.now()
            ));

            document.add(new Paragraph(
                    "Data source: All available sales history"
            ));

            if (!churnOnly) {

                document.add(new Paragraph(
                        "Forecast months: " + months
                ));
            }

            document.add(new Paragraph(
                    "Predictions are estimates, not guarantees."
            ));

            document.add(new Paragraph(
                    "Churn scores are rule-based, not probabilities."
            ));

            document.add(new Paragraph(" "));

            for (ReportSection section : sections) {

                document.add(new Paragraph(
                        section.title(),
                        headingFont
                ));

                if (section.rows().isEmpty()) {

                    document.add(new Paragraph(
                            "No records available."
                    ));

                    document.add(new Paragraph(" "));

                    continue;
                }

                PdfPTable table = new PdfPTable(
                        section.headers().length
                );

                table.setWidthPercentage(100);

                table.setSpacingBefore(8);

                table.setSpacingAfter(15);

                table.setHeaderRows(1);

                for (String header : section.headers()) {

                    PdfPCell cell = new PdfPCell(
                            new Phrase(header, headerFont)
                    );

                    cell.setBackgroundColor(PRIMARY);

                    cell.setPadding(7);

                    table.addCell(cell);
                }

                int index = 0;

                for (List<Object> row : section.rows()) {

                    for (Object value : row) {

                        PdfPCell cell = new PdfPCell(
                                new Phrase(
                                    text(value),
                                    bodyFont
                                )
                        );

                        cell.setPadding(6);

                        if (index % 2 == 0) {

                            cell.setBackgroundColor(
                                    new Color(245, 243, 255)
                            );
                        }

                        table.addCell(cell);
                    }

                    index++;
                }

                document.add(table);
            }

            document.add(new Paragraph(
                    "Generated by Client Sphere CRM | Confidential"
            ));

        } finally {

            document.close();
        }

        return output.toByteArray();
    }

    // =====================================
    // PUBLIC REPORT METHODS
    // =====================================

    public byte[] generateAiExcelReport(int months)
            throws IOException {

        return generateExcel(months, false);
    }

    public byte[] generateAiPdfReport(int months)
            throws DocumentException {

        return generatePdf(months, false);
    }

    public byte[] generateChurnExcelReport()
            throws IOException {

        return generateExcel(3, true);
    }

    public byte[] generateChurnPdfReport()
            throws DocumentException {

        return generatePdf(3, true);
    }
}