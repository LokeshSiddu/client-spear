import { useState } from "react";

import {
  Users,
  UserPlus,
  ShoppingCart,
  Wallet,
  ShieldAlert,
  Brain,
  FileText,
  FileSpreadsheet,
  CalendarDays,
  Download,
  LoaderCircle,
  CheckCircle2,
  AlertCircle,
  RotateCcw,
  Info,
} from "lucide-react";

import { downloadReport } from "../services/reportService";

import "../styles/Reports.css";

const reportList = [
  {
    id: "customers",
    title: "Customer Report",
    description:
      "Export customer information, contact details, company and relationship status.",
    icon: Users,
    color: "blue",
    type: "Historical Data",
  },
  {
    id: "leads",
    title: "Lead Report",
    description:
      "Analyze sales opportunities, lead sources, priorities and conversion status.",
    icon: UserPlus,
    color: "purple",
    type: "Historical Data",
  },
  {
    id: "sales",
    title: "Sales Report",
    description:
      "Download sales transactions, products, quantities and payment information.",
    icon: ShoppingCart,
    color: "green",
    type: "Historical Data",
  },
  {
    id: "revenue",
    title: "Revenue Report",
    description:
      "Review total sales revenue, received payments and outstanding balances.",
    icon: Wallet,
    color: "orange",
    type: "Financial Data",
  },
  {
    id: "churn",
    title: "Customer Risk Report",
    description:
      "Identify customers at risk of leaving using purchase history and risk scoring.",
    icon: ShieldAlert,
    color: "red",
    type: "AI Insights",
  },
  {
    id: "ai",
    title: "AI Business Insights",
    description:
      "Export sales forecasts, product demand predictions and business recommendations.",
    icon: Brain,
    color: "violet",
    type: "AI Insights",
  },
];

export default function Reports() {
  const [startDate, setStartDate] = useState("");
  const [endDate, setEndDate] = useState("");
  const [months, setMonths] = useState(3);

  const [downloading, setDownloading] =
    useState(null);

  const [success, setSuccess] = useState("");
  const [error, setError] = useState("");

  const [history, setHistory] = useState([]);

  const resetFilters = () => {
    setStartDate("");
    setEndDate("");
    setMonths(3);
    setError("");
    setSuccess("");
  };

  const handleDownload = async (report, format) => {
    if (downloading) return;

    setError("");
    setSuccess("");

    const isHistorical =
      report.id !== "ai" &&
      report.id !== "churn";

    if (
      isHistorical &&
      startDate &&
      endDate &&
      startDate > endDate
    ) {
      setError(
        "Start date cannot be after end date."
      );
      return;
    }

    const key = `${report.id}-${format}`;

    setDownloading(key);

    try {
      const fileName = await downloadReport(
        report.id,
        format,
        {
          startDate,
          endDate,
          months,
        }
      );

      setSuccess(
        `${report.title} download started successfully.`
      );

      setHistory((previous) => [
        {
          id: crypto.randomUUID(),
          name: report.title,
          fileName,
          format: format.toUpperCase(),
          time: new Date().toLocaleString(),
        },
        ...previous,
      ].slice(0, 10));

    } catch (err) {
      setError(err.message);
    } finally {
      setDownloading(null);
    }
  };

  return (
    <div className="reports-page">

      {/* Page Header */}

      <div className="reports-heading">
        <div>
          <div className="reports-eyebrow">
            BUSINESS INTELLIGENCE
          </div>

          <h1>Reports & Export</h1>

          <p>
            Transform your business data into
            downloadable reports and actionable
            insights.
          </p>
        </div>

        <div className="reports-heading-icon">
          <FileText size={35} />
        </div>
      </div>

      {/* Summary Cards */}

      <div className="reports-summary">

        <div className="reports-summary-card">
          <FileText size={25} />
          <div>
            <span>Available Reports</span>
            <h2>6</h2>
          </div>
        </div>

        <div className="reports-summary-card">
          <FileSpreadsheet size={25} />
          <div>
            <span>Export Formats</span>
            <h2>2</h2>
          </div>
        </div>

        <div className="reports-summary-card">
          <Brain size={25} />
          <div>
            <span>AI Reports</span>
            <h2>2</h2>
          </div>
        </div>

        <div className="reports-summary-card">
          <Download size={25} />
          <div>
            <span>Recent Exports</span>
            <h2>{history.length}</h2>
          </div>
        </div>

      </div>

      {/* Filters */}

      <section className="reports-filter-card">

        <div className="reports-section-heading">
          <div>
            <h2>
              <CalendarDays size={21} />
              Report Filters
            </h2>

            <p>
              Customize the reporting period
              and AI forecast duration.
            </p>
          </div>

          <button
            className="reports-reset"
            onClick={resetFilters}
            disabled={!!downloading}
          >
            <RotateCcw size={16} />
            Reset
          </button>
        </div>

        <div className="reports-filter-grid">

          <label>
            Start Date
            <input
              type="date"
              value={startDate}
              max={endDate || undefined}
              onChange={(e) =>
                setStartDate(e.target.value)
              }
            />
          </label>

          <label>
            End Date
            <input
              type="date"
              value={endDate}
              min={startDate || undefined}
              onChange={(e) =>
                setEndDate(e.target.value)
              }
            />
          </label>

          <label>
            AI Forecast Duration
            <select
              value={months}
              onChange={(e) =>
                setMonths(Number(e.target.value))
              }
            >
              <option value={3}>3 Months</option>
              <option value={6}>6 Months</option>
              <option value={12}>12 Months</option>
            </select>
          </label>

        </div>

        <div className="reports-filter-note">
          <Info size={17} />
          <span>
            Leave dates empty to export all records.
            AI reports use all available sales
            history, regardless of the date filters.
          </span>
        </div>

      </section>

      {/* Messages */}

      {success && (
        <div
          className="reports-message success"
          role="status"
        >
          <CheckCircle2 size={21} />
          {success}
        </div>
      )}

      {error && (
        <div
          className="reports-message error"
          role="alert"
        >
          <AlertCircle size={21} />
          {error}
        </div>
      )}

      {/* Report Cards */}

      <div className="reports-section-heading">
        <div>
          <h2>Available Reports</h2>
          <p>
            Choose a report and download
            your preferred file format.
          </p>
        </div>
      </div>

      <div className="reports-grid">

        {reportList.map((report) => {
          const Icon = report.icon;

          return (
            <article
              key={report.id}
              className="report-card"
            >

              <div className="report-card-top">

                <div
                  className={
                    `report-icon ${report.color}`
                  }
                >
                  <Icon size={28} />
                </div>

                <span className="report-type">
                  {report.type}
                </span>

              </div>

              <h3>{report.title}</h3>

              <p>{report.description}</p>

              <div className="report-actions">

                <button
                  className="report-pdf-button"
                  disabled={!!downloading}
                  onClick={() =>
                    handleDownload(report, "pdf")
                  }
                >
                  {downloading ===
                  `${report.id}-pdf` ? (
                    <LoaderCircle
                      className="report-spinner"
                      size={18}
                    />
                  ) : (
                    <FileText size={18} />
                  )}

                  {downloading ===
                  `${report.id}-pdf`
                    ? "Generating..."
                    : "Download PDF"}
                </button>

                <button
                  className="report-excel-button"
                  disabled={!!downloading}
                  onClick={() =>
                    handleDownload(report, "excel")
                  }
                >
                  {downloading ===
                  `${report.id}-excel` ? (
                    <LoaderCircle
                      className="report-spinner"
                      size={18}
                    />
                  ) : (
                    <FileSpreadsheet size={18} />
                  )}

                  {downloading ===
                  `${report.id}-excel`
                    ? "Generating..."
                    : "Download Excel"}
                </button>

              </div>

            </article>
          );
        })}

      </div>

      {/* Download History */}

      <section className="reports-history">

        <div className="reports-section-heading">
          <div>
            <h2>Recent Exports</h2>
            <p>
              Reports requested during this
              page session.
            </p>
          </div>
        </div>

        {history.length === 0 ? (

          <div className="reports-empty">
            <Download size={38} />
            <h3>No reports exported yet</h3>
            <p>
              Download any report to see it here.
            </p>
          </div>

        ) : (

          <div className="reports-table-wrapper">

            <table className="reports-table">

              <thead>
                <tr>
                  <th>Report</th>
                  <th>File Name</th>
                  <th>Format</th>
                  <th>Date & Time</th>
                  <th>Status</th>
                </tr>
              </thead>

              <tbody>
                {history.map((item) => (
                  <tr key={item.id}>
                    <td>{item.name}</td>
                    <td>{item.fileName}</td>
                    <td>{item.format}</td>
                    <td>{item.time}</td>
                    <td>
                      <span className="report-completed">
                        Generated
                      </span>
                    </td>
                  </tr>
                ))}
              </tbody>

            </table>

          </div>

        )}

      </section>

      <div className="reports-disclaimer">
        <ShieldAlert size={20} />
        <p>
          Reports contain confidential business
          information. AI forecasts are estimates,
          and customer risk scores are indicators,
          not guaranteed outcomes.
        </p>
      </div>

    </div>
  );
}