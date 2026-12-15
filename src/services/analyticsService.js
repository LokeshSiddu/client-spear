import api from "./api";

// Get historical business analytics

export const getAnalytics = async (
  year = new Date().getFullYear()
) => {
  const response = await api.get("/analytics", {
    params: { year },
  });

  return response.data;
};