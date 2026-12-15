import api from "./api";

export const downloadReport = async (
  reportType,
  format,
  filters = {}
) => {
  const params = { format };

  const aiReport =
    reportType === "ai" || reportType === "churn";

  // Historical report filters
  if (!aiReport) {
    if (filters.startDate) {
      params.startDate = filters.startDate;
    }

    if (filters.endDate) {
      params.endDate = filters.endDate;
    }
  }

  // AI forecast duration
  if (reportType === "ai") {
    params.months = filters.months || 3;
  }

  try {
    const response = await api.get(
      `/reports/${reportType}`,
      {
        params,
        responseType: "blob",
        timeout: 180000,
      }
    );

    const extension =
      format === "pdf" ? "pdf" : "xlsx";

    const reportNames = {
      customers: "Customers",
      leads: "Leads",
      sales: "Sales",
      revenue: "Revenue",
      churn: "Customer_Risk",
      ai: "AI_Insights",
    };

    const date = new Date()
      .toLocaleDateString("en-CA");

    const fileName =
      `ClientSphere_${reportNames[reportType]}_${date}.${extension}`;

    const blob = new Blob(
      [response.data],
      {
        type:
          format === "pdf"
            ? "application/pdf"
            : "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
      }
    );

    const url = window.URL.createObjectURL(blob);

    const link = document.createElement("a");

    link.href = url;
    link.download = fileName;

    document.body.appendChild(link);

    link.click();
    link.remove();

    setTimeout(() => {
      window.URL.revokeObjectURL(url);
    }, 1000);

    return fileName;

  } catch (error) {
    let message = "Unable to download report.";

    const data = error.response?.data;

    if (data instanceof Blob) {
      try {
        const text = await data.text();
        const json = JSON.parse(text);

        message =
          json.message ||
          json.detail ||
          json.error ||
          message;
      } catch {
        // Keep default error message
      }
    } else {
      message =
        data?.message ||
        error.message ||
        message;
    }

    if (error.response?.status === 401) {
      message = "Please log in again.";
    }

    if (error.response?.status === 403) {
      message = "Access denied.";
    }

    if (error.response?.status === 503) {
      message = "Python AI service is unavailable.";
    }

    throw new Error(message);
  }
};