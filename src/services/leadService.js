import api from "./api";
import { getCsrfToken } from "./authService";

const csrfConfig = async () => {
  const csrf = await getCsrfToken();

  return {
    headers: {
      [csrf.headerName]: csrf.token
    }
  };
};

// Get all leads
export const getLeads = async () => {
  const response = await api.get("/leads");
  return response.data;
};

// Create lead
export const createLead = async (data) => {
  const response = await api.post(
    "/leads",
    data,
    await csrfConfig()
  );

  return response.data;
};

// Update lead
export const updateLead = async (id, data) => {
  const response = await api.put(
    `/leads/${id}`,
    data,
    await csrfConfig()
  );

  return response.data;
};

// Delete lead
export const deleteLead = async (id) => {
  await api.delete(
    `/leads/${id}`,
    await csrfConfig()
  );
};

// Search leads
export const searchLeads = async (keyword) => {
  const response = await api.get("/leads/search", {
    params: { keyword }
  });

  return response.data;
};

// Get statistics
export const getLeadStats = async () => {
  const response = await api.get("/leads/stats");
  return response.data;
};

// Convert lead into customer
export const convertLead = async (id) => {
  const response = await api.post(
    `/leads/${id}/convert`,
    null,
    await csrfConfig()
  );

  return response.data;
};