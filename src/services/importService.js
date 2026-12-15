import api from "./api";
import { getCsrfToken } from "./authService";

const uploadFile = async (
  endpoint,
  file,
  onProgress
) => {
  const csrf = await getCsrfToken();

  const formData = new FormData();

  formData.append("file", file);

  const response = await api.post(
    endpoint,
    formData,
    {
      headers: {
        "Content-Type": undefined,
        [csrf.headerName]: csrf.token,
      },

      onUploadProgress: (event) => {
        if (event.total && onProgress) {
          const percentage = Math.round(
            (event.loaded * 100) / event.total
          );

          onProgress(percentage);
        }
      },
    }
  );

  return response.data;
};

export const importCustomers = (
  file,
  onProgress
) => {
  return uploadFile(
    "/import/customers",
    file,
    onProgress
  );
};

export const importSales = (
  file,
  onProgress
) => {
  return uploadFile(
    "/import/sales",
    file,
    onProgress
  );
};

export const getImportFormats = async () => {
  const response = await api.get(
    "/import/formats"
  );

  return response.data;
};