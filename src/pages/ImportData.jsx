import { useState, useRef } from "react";

import {
  UploadCloud,
  Users,
  ShoppingCart,
  Download,
  FileSpreadsheet,
  CheckCircle,
  AlertCircle,
  Copy,
  XCircle,
  X,
  BarChart3,
} from "lucide-react";

import {
  importCustomers,
  importSales,
} from "../services/importService";

import "../styles/ImportData.css";

export default function ImportData() {
  const [importType, setImportType] =
    useState("customers");

  const [file, setFile] = useState(null);

  const [dragging, setDragging] =
    useState(false);

  const [uploading, setUploading] =
    useState(false);

  const [progress, setProgress] =
    useState(0);

  const [result, setResult] =
    useState(null);

  const [error, setError] =
    useState("");

  const fileInput = useRef(null);

  // Select import category
  const changeImportType = (type) => {
    if (uploading) return;

    setImportType(type);
    setFile(null);
    setResult(null);
    setError("");
    setProgress(0);

    if (fileInput.current) {
      fileInput.current.value = "";
    }
  };

  // Validate selected file
  const selectFile = (selectedFile) => {
    if (!selectedFile || uploading) return;

    setError("");
    setResult(null);
    setFile(null);
    setProgress(0);

    const extension = selectedFile.name
      .split(".")
      .pop()
      .toLowerCase();

    if (
      !["xlsx", "xls", "csv"].includes(extension)
    ) {
      setError(
        "Only XLSX, XLS and CSV files are supported."
      );

      return;
    }

    if (selectedFile.size === 0) {
      setError("The selected file is empty.");
      return;
    }

    if (
      selectedFile.size >
      10 * 1024 * 1024
    ) {
      setError(
        "File size cannot exceed 10 MB."
      );

      return;
    }

    setFile(selectedFile);
  };

  // Drag and drop
  const handleDrop = (event) => {
    event.preventDefault();

    setDragging(false);

    if (uploading) return;

    selectFile(event.dataTransfer.files[0]);
  };

  // Remove selected file
  const removeFile = () => {
    setFile(null);
    setProgress(0);
    setError("");
    setResult(null);

    if (fileInput.current) {
      fileInput.current.value = "";
    }
  };

  // Upload selected file
  const handleImport = async () => {
    if (!file || uploading) return;

    setUploading(true);
    setError("");
    setResult(null);
    setProgress(0);

    try {
      const response =
        importType === "customers"
          ? await importCustomers(
              file,
              setProgress
            )
          : await importSales(
              file,
              setProgress
            );

      setResult(response);
      setProgress(100);

    } catch (err) {
      const status = err.response?.status;

      if (status === 401) {
        setError(
          "Your session has expired. Please log in again."
        );

      } else if (status === 403) {
        setError(
          "Upload was denied. Refresh the page and try again."
        );

      } else if (status === 413) {
        setError(
          "The uploaded file is too large."
        );

      } else {
        setError(
          err.response?.data?.message ||
          err.response?.data?.detail ||
          "Unable to confirm the import. Check your records before retrying."
        );
      }

    } finally {
      setUploading(false);
    }
  };

  // Download CSV template
  const downloadTemplate = () => {
    let content;
    let fileName;

    if (importType === "customers") {
      fileName = "Customer_Import_Template.csv";

      content = [
        "Full Name,Email,Phone,Company,Address,Status,Notes",
        "Sample Customer,sample@example.com,9876543210,Sample Company,Chennai,Active,Sample record",
      ].join("\n");

    } else {
      fileName = "Sales_Import_Template.csv";

      content = [
        "Transaction Reference,Customer Email,Product Name,Category,Quantity,Unit Price,Discount,Paid Amount,Payment Method,Sale Date,Notes",
        "TX-SAMPLE-001,sample@example.com,Laptop,Electronics,2,40000,5000,50000,UPI,2024-06-15,Sample transaction",
      ].join("\n");
    }

    const blob = new Blob(
      ["\uFEFF", content],
      { type: "text/csv;charset=utf-8;" }
    );

    const url = URL.createObjectURL(blob);

    const link = document.createElement("a");

    link.href = url;
    link.download = fileName;

    document.body.appendChild(link);
    link.click();
    link.remove();

    setTimeout(
      () => URL.revokeObjectURL(url),
      1000
    );
  };

  return (
    <div className="import-page">

      <div className="import-heading">
        <div>
          <h1>Import Business Data</h1>

          <p>
            Transform your historical records
            into valuable business insights.
          </p>
        </div>

        <div className="import-heading-icon">
          <UploadCloud size={30} />
        </div>
      </div>

      {/* Import category */}

      <div className="import-type-grid">

        <button
          type="button"
          disabled={uploading}
          className={`import-type-card ${
            importType === "customers"
              ? "selected"
              : ""
          }`}
          onClick={() =>
            changeImportType("customers")
          }
        >
          <div className="import-icon blue">
            <Users size={26} />
          </div>

          <div>
            <h3>Import Customers</h3>

            <p>
              Upload customer details and
              contact information.
            </p>
          </div>
        </button>

        <button
          type="button"
          disabled={uploading}
          className={`import-type-card ${
            importType === "sales"
              ? "selected"
              : ""
          }`}
          onClick={() =>
            changeImportType("sales")
          }
        >
          <div className="import-icon green">
            <ShoppingCart size={26} />
          </div>

          <div>
            <h3>Import Sales</h3>

            <p>
              Upload historical transactions
              and payment records.
            </p>
          </div>
        </button>

      </div>

      {/* Upload section */}

      <div className="import-card">

        <h2>Upload Your File</h2>

        <p className="import-description">
          Select an Excel or CSV file
          containing your business records.
        </p>

        <div
          className={`import-dropzone ${
            dragging ? "dragging" : ""
          }`}

          onDragOver={(event) => {
            event.preventDefault();

            if (!uploading) {
              setDragging(true);
            }
          }}

          onDragLeave={() =>
            setDragging(false)
          }

          onDrop={handleDrop}
        >

          <UploadCloud
            size={52}
            className="import-upload-icon"
          />

          <h3>
            Drag and drop your file here
          </h3>

          <p>or select a file from your device</p>

          <input
            type="file"
            accept=".xlsx,.xls,.csv"
            ref={fileInput}
            hidden
            disabled={uploading}

            onChange={(event) => {
              selectFile(
                event.target.files[0]
              );

              event.target.value = "";
            }}
          />

          <button
            type="button"
            className="import-primary-btn"
            disabled={uploading}
            onClick={() =>
              fileInput.current?.click()
            }
          >
            Browse Files
          </button>

          <small>
            XLSX, XLS, CSV · Maximum 10 MB
          </small>

        </div>

        {/* Selected file */}

        {file && (
          <div className="import-selected-file">

            <FileSpreadsheet
              size={32}
              color="#16a34a"
            />

            <div className="import-file-details">
              <strong>{file.name}</strong>

              <p>
                {(file.size / 1024).toFixed(2)}
                {" "}KB
              </p>
            </div>

            <button
              type="button"
              className="import-remove-btn"
              disabled={uploading}
              onClick={removeFile}
              aria-label="Remove file"
            >
              <X size={20} />
            </button>

          </div>
        )}

        {/* Download template */}

        <button
          type="button"
          className="import-template-btn"
          onClick={downloadTemplate}
        >
          <Download size={18} />

          Download sample CSV template
        </button>

        {importType === "sales" && (
          <div className="import-info">
            Import customers first. Sales must
            reference an existing customer ID
            or email address. Replace the
            sample transaction reference
            with your actual unique reference.
          </div>
        )}

        {/* Upload progress */}

        {uploading && (
          <div className="import-progress">

            <div className="import-progress-label">
              <span>
                {progress === 100
                  ? "Processing records..."
                  : "Uploading file..."}
              </span>

              <strong>{progress}%</strong>
            </div>

            <div className="import-progress-track">
              <div
                className="import-progress-fill"
                style={{
                  width: `${progress}%`,
                }}
              />
            </div>

          </div>
        )}

        {/* Error message */}

        {error && (
          <div
            className="import-error"
            role="alert"
          >
            <AlertCircle size={20} />

            <span>{error}</span>
          </div>
        )}

        <button
          type="button"
          className="import-submit-btn"
          disabled={!file || uploading}
          onClick={handleImport}
        >
          <UploadCloud size={20} />

          {uploading
            ? "Importing Data..."
            : "Import Data"}
        </button>

      </div>

      {/* Import results */}

      {result && (
        <div className="import-card">

          <h2>Import Results</h2>

          <div className="import-result-message">
            <strong>{result.message}</strong>

            <p>
              Total records: {result.totalRows}
            </p>
          </div>

          <div className="import-result-grid">

            <div className="import-result-card">
              <div className="import-icon green">
                <CheckCircle size={24} />
              </div>

              <p>Successfully Imported</p>

              <h2>{result.successfulRows}</h2>
            </div>

            <div className="import-result-card">
              <div className="import-icon orange">
                <Copy size={24} />
              </div>

              <p>Duplicate Records</p>

              <h2>{result.duplicateRows}</h2>
            </div>

            <div className="import-result-card">
              <div className="import-icon red">
                <XCircle size={24} />
              </div>

              <p>Failed Records</p>

              <h2>{result.failedRows}</h2>
            </div>

            <div className="import-result-card">
              <div className="import-icon blue">
                <BarChart3 size={24} />
              </div>

              <p>Success Rate</p>

              <h2>{result.successRate}%</h2>
            </div>

          </div>

          <div className="import-progress-track">
            <div
              className="import-success-fill"
              style={{
                width: `${result.successRate}%`,
              }}
            />
          </div>

          {result.errors?.length > 0 && (
            <div className="import-error-report">

              <h3>Skipped Record Details</h3>

              {result.errors.map(
                (message, index) => (
                  <div
                    className="import-error-row"
                    key={index}
                  >
                    <AlertCircle size={16} />

                    <span>{message}</span>
                  </div>
                )
              )}

            </div>
          )}

        </div>
      )}

      {/* Instructions */}

      <div className="import-card">

        <h2>Import Guidelines</h2>

        <div className="import-guidelines">

          <p>
            1. Download the sample template.
          </p>

          <p>
            2. Replace sample rows with your
            actual business records.
          </p>

          <p>
            3. Use YYYY-MM-DD for sale dates.
          </p>

          <p>
            4. Import customer records before
            importing sales.
          </p>

          <p>
            5. Use unique transaction references
            for historical sales.
          </p>

          <p>
            6. Maximum 10,000 records per upload.
          </p>

          <p>
            7. Remove Excel formulas and paste
            their values before uploading.
          </p>

        </div>

      </div>

    </div>
  );
}