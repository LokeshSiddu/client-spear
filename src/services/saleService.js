import api from "./api";
import { getCsrfToken } from "./authService";

const csrfConfig = async () => {
  const csrf = await getCsrfToken();

  return {
    headers: {
      [csrf.headerName]: csrf.token,
    },
  };
};

// Get all sales
export const getSales = async () => {
  const response = await api.get("/sales");
  return response.data;
};

// Add sale
export const createSale = async (data) => {
  const response = await api.post(
    "/sales",
    data,
    await csrfConfig()
  );

  return response.data;
};

// Update sale
export const updateSale = async (id, data) => {
  const response = await api.put(
    `/sales/${id}`,
    data,
    await csrfConfig()
  );

  return response.data;
};

// Delete sale
export const deleteSale = async (id) => {
  await api.delete(
    `/sales/${id}`,
    await csrfConfig()
  );
};

// Get sales statistics
export const getSaleStats = async () => {
  const response = await api.get("/sales/stats");
  return response.data;
};

// Search sales
export const searchSales = async (keyword) => {
  const response = await api.get("/sales/search", {
    params: { keyword },
  });

  return response.data;
};

// Get customer purchase history
export const getCustomerSales = async (customerId) => {
  const response = await api.get(
    `/sales/customer/${customerId}`
  );

  return response.data;
};

// Get yearly analytics
export const getYearlySales = async () => {
  const response = await api.get(
    "/sales/analytics/yearly"
  );

  return response.data;
};

// Get monthly analytics
export const getMonthlySales = async (year) => {
  const response = await api.get(
    "/sales/analytics/monthly",
    { params: { year } }
  );

  return response.data;
};

// Get category analytics
export const getCategoryWiseSales = async () => {
  const response = await api.get(
    "/sales/analytics/categories"
  );

  return response.data;
};

// Get top customers
export const getTopCustomers = async () => {
  const response = await api.get(
    "/sales/analytics/top-customers"
  );

  return response.data;
};
