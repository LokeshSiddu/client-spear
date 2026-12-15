import api from "./api";
import { getCsrfToken } from "./authService";

// Security token
const csrfConfig = async () => {
  const csrf = await getCsrfToken();

  return {
    headers: {
      [csrf.headerName]: csrf.token
    }
  };
};

// Get all customers
export const getCustomers = async () => {
  const response = await api.get("/customers");
  return response.data;
};

// Add customer
export const createCustomer = async (data) => {
  const response = await api.post(
    "/customers",
    data,
    await csrfConfig()
  );
  return response.data;
};

// Update customer
export const updateCustomer = async (id, data) => {
  const response = await api.put(
    `/customers/${id}`,
    data,
    await csrfConfig()
  );
  return response.data;
};

// Delete customer
export const deleteCustomer = async (id) => {
  await api.delete(
    `/customers/${id}`,
    await csrfConfig()
  );
};

// Customer statistics
export const getCustomerStats = async () => {
  const response = await api.get("/customers/stats");
  return response.data;
};

// Search customers
export const searchCustomers = async (keyword) => {
  const response = await api.get("/customers/search", {
    params: { keyword }
  });
  return response.data;
};
