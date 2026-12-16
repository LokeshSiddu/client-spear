package com.clientsphere.backend.dto;

import java.util.ArrayList;
import java.util.List;

public class ImportResponse {

    private String fileName;

    private String importType;

    private int totalRows;

    private int successfulRows;

    private int failedRows;

    private int duplicateRows;

    private String message;

    private List<String> errors = new ArrayList<>();

    public ImportResponse() {
    }

    public ImportResponse(
            String fileName,
            String importType) {

        this.fileName = fileName;
        this.importType = importType;
    }

    public String getFileName() {
        return fileName;
    }

    public void setFileName(String fileName) {
        this.fileName = fileName;
    }

    public String getImportType() {
        return importType;
    }

    public void setImportType(String importType) {
        this.importType = importType;
    }

    public int getTotalRows() {
        return totalRows;
    }

    public int getSuccessfulRows() {
        return successfulRows;
    }

    public int getFailedRows() {
        return failedRows;
    }

    public int getDuplicateRows() {
        return duplicateRows;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }

    public List<String> getErrors() {
        return errors;
    }

    // Record a successful import
    public void addSuccess() {

        totalRows++;
        successfulRows++;
    }

    // Record a failed import
    public void addFailure(
            int rowNumber,
            String reason) {

        totalRows++;
        failedRows++;

        errors.add(
            "Row " + rowNumber + ": " + reason
        );
    }

    // Record a duplicate entry
    public void addDuplicate(
            int rowNumber,
            String reason) {

        totalRows++;
        duplicateRows++;

        errors.add(
            "Row " + rowNumber +
            ": Duplicate - " + reason
        );
    }

    // Calculate import success percentage
    public double getSuccessRate() {

        if (totalRows == 0) {
            return 0.0;
        }

        return Math.round(
            ((double) successfulRows /
                totalRows) * 10000.0
        ) / 100.0;
    }

    // Generate final import message
    public void completeImport() {

        if (totalRows == 0) {

            message = "No data records found";

        } else if (successfulRows == totalRows) {

            message = "All records imported successfully";

        } else if (successfulRows == 0) {

            message = "No new records imported";

        } else {

            message = "Import completed with some skipped records";
        }
    }
}
