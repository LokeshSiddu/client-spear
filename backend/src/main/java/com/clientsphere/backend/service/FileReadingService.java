package com.clientsphere.backend.service;

import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;

import org.apache.poi.ss.usermodel.*;

import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVParser;
import org.apache.commons.csv.CSVRecord;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.PushbackReader;
import java.nio.charset.StandardCharsets;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.LinkedHashMap;
import java.util.HashSet;
import java.util.Set;
import java.util.Locale;

@Service
public class FileReadingService {

    private static final long MAX_FILE_SIZE =
        10L * 1024 * 1024;

    private static final int MAX_ROWS = 10000;

    private static final int MAX_COLUMNS = 50;

    private static final int MAX_CELL_LENGTH = 10000;

    // Identify the file format
    public List<Map<String, String>> readFile(
            MultipartFile file) {

        validateFile(file);

        String fileName = file.getOriginalFilename()
            .toLowerCase(Locale.ROOT);

        try {

            if (fileName.endsWith(".xlsx") ||
                fileName.endsWith(".xls")) {

                return readExcel(file);
            }

            if (fileName.endsWith(".csv")) {

                return readCsv(file);
            }

            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Unsupported file format"
            );

        } catch (ResponseStatusException ex) {

            throw ex;

        } catch (Exception ex) {

            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Unable to read file. Check the file format and contents."
            );
        }
    }

    // Validate uploaded file
    private void validateFile(MultipartFile file) {

        if (file == null || file.isEmpty()) {

            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Please upload a file"
            );
        }

        if (file.getSize() > MAX_FILE_SIZE) {

            throw new ResponseStatusException(
                HttpStatus.CONTENT_TOO_LARGE,
                "File size cannot exceed 10 MB"
            );
        }

        String fileName = file.getOriginalFilename();

        if (fileName == null ||
            fileName.isBlank()) {

            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Invalid file name"
            );
        }

        String lowerName =
            fileName.toLowerCase(Locale.ROOT);

        if (!lowerName.endsWith(".xlsx") &&
            !lowerName.endsWith(".xls") &&
            !lowerName.endsWith(".csv")) {

            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Only XLSX, XLS and CSV files are supported"
            );
        }
    }

    // Read Excel files
    private List<Map<String, String>> readExcel(
            MultipartFile file) throws Exception {

        List<Map<String, String>> records =
            new ArrayList<>();

        try (
            InputStream input = file.getInputStream();

            Workbook workbook =
                WorkbookFactory.create(input)
        ) {

            if (workbook.getNumberOfSheets() == 0) {

                throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Excel file contains no sheets"
                );
            }

            // Read the first worksheet
            Sheet sheet = workbook.getSheetAt(0);

            DataFormatter formatter =
                new DataFormatter(Locale.US);

            Row headerRow = sheet.getRow(0);

            if (headerRow == null) {

                throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Excel header row is missing"
                );
            }

            int columnCount =
                headerRow.getLastCellNum();

            validateColumnCount(columnCount);

            List<String> headers =
                new ArrayList<>();

            Set<String> uniqueHeaders =
                new HashSet<>();

            // Read column names
            for (int i = 0; i < columnCount; i++) {

                String header = normalizeHeader(
                    readCell(headerRow.getCell(i), formatter)
                );

                validateHeader(header, uniqueHeaders);

                headers.add(header);
            }

            // Read data rows
            for (int i = 1;
                 i <= sheet.getLastRowNum();
                 i++) {

                Row row = sheet.getRow(i);

                if (row == null) {
                    continue;
                }

                if (row.getLastCellNum() > columnCount) {

                    throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Unexpected extra columns at row " +
                        (i + 1)
                    );
                }

                Map<String, String> record =
                    new LinkedHashMap<>();

                boolean emptyRow = true;

                for (int j = 0; j < columnCount; j++) {

                    Cell cell = row.getCell(j);

                    String value =
                        readCell(cell, formatter);

                    validateCellLength(value);

                    if (!value.isBlank()) {
                        emptyRow = false;
                    }

                    record.put(headers.get(j), value);
                }

                if (!emptyRow) {

                    validateRowLimit(records.size());

                    record.put(
                        "_rowNumber",
                        String.valueOf(i + 1)
                    );

                    records.add(record);
                }
            }
        }

        return records;
    }

    // Read CSV files
    private List<Map<String, String>> readCsv(
            MultipartFile file) throws Exception {

        List<Map<String, String>> records =
            new ArrayList<>();

        CSVFormat format = CSVFormat.DEFAULT
            .builder()
            .setHeader()
            .setSkipHeaderRecord(true)
            .setIgnoreEmptyLines(true)
            .setTrim(true)
            .get();

        try (
            PushbackReader reader =
                new PushbackReader(
                    new InputStreamReader(
                        file.getInputStream(),
                        StandardCharsets.UTF_8
                    ),
                    1
                )
        ) {

            // Remove optional UTF-8 BOM
            int firstCharacter = reader.read();

            if (firstCharacter != -1 &&
                firstCharacter != 0xFEFF) {

                reader.unread(firstCharacter);
            }

            try (
                CSVParser parser = format.parse(reader)
            ) {

                List<String> originalHeaders =
                    parser.getHeaderNames();

                validateColumnCount(
                    originalHeaders.size()
                );

                List<String> headers =
                    new ArrayList<>();

                Set<String> uniqueHeaders =
                    new HashSet<>();

                for (String original : originalHeaders) {

                    String header =
                        normalizeHeader(original);

                    validateHeader(
                        header, uniqueHeaders
                    );

                    headers.add(header);
                }

                for (CSVRecord csvRecord : parser) {

                    if (csvRecord.size() != headers.size()) {

                        throw new ResponseStatusException(
                            HttpStatus.BAD_REQUEST,
                            "Incorrect number of columns in CSV record " +
                            csvRecord.getRecordNumber()
                        );
                    }

                    Map<String, String> record =
                        new LinkedHashMap<>();

                    boolean emptyRow = true;

                    for (int i = 0;
                         i < headers.size();
                         i++) {

                        String value =
                            csvRecord.get(i).trim();

                        validateCellLength(value);

                        if (!value.isBlank()) {
                            emptyRow = false;
                        }

                        record.put(
                            headers.get(i), value
                        );
                    }

                    if (!emptyRow) {

                        validateRowLimit(records.size());

                        record.put(
                            "_rowNumber",
                            String.valueOf(
                                csvRecord.getRecordNumber() + 1
                            )
                        );

                        records.add(record);
                    }
                }
            }
        }

        return records;
    }

    // Convert Excel cells into strings
    private String readCell(
            Cell cell,
            DataFormatter formatter) {

        if (cell == null) {
            return "";
        }

        if (cell.getCellType() == CellType.FORMULA) {

            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Excel formulas are not supported. Paste values before uploading."
            );
        }

        if (cell.getCellType() == CellType.ERROR) {

            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Excel contains an invalid cell"
            );
        }

        // Convert Excel dates to YYYY-MM-DD
        if (cell.getCellType() == CellType.NUMERIC &&
            DateUtil.isCellDateFormatted(cell)) {

            return cell.getLocalDateTimeCellValue()
                .toLocalDate()
                .toString();
        }

        return formatter.formatCellValue(cell).trim();
    }

    // Standardize column names
    private String normalizeHeader(String header) {

        if (header == null) {
            return "";
        }

        return header.trim()
            .toLowerCase(Locale.ROOT)
            .replaceAll("[\\s_-]+", "");
    }

    // Validate column names
    private void validateHeader(
            String header,
            Set<String> uniqueHeaders) {

        if (header.isBlank()) {

            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Column names cannot be empty"
            );
        }

        if (header.equals("rownumber")) {

            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Row number is a reserved column name"
            );
        }

        if (!uniqueHeaders.add(header)) {

            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Duplicate column name: " + header
            );
        }
    }

    // Validate number of columns
    private void validateColumnCount(int count) {

        if (count <= 0 || count > MAX_COLUMNS) {

            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "File must contain between 1 and 50 columns"
            );
        }
    }

    // Restrict number of records
    private void validateRowLimit(int currentSize) {

        if (currentSize >= MAX_ROWS) {

            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Maximum 10000 data rows allowed per upload"
            );
        }
    }

    // Restrict individual cell length
    private void validateCellLength(String value) {

        if (value.length() > MAX_CELL_LENGTH) {

            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Cell content exceeds allowed length"
            );
        }
    }
}