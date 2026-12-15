import api from "./api";

export const checkAIHealth = async () => {
  const response = await api.get("/ai/health");
  return response.data;
};

export const getPreprocessedData = async () => {
  const response = await api.get("/ai/preprocess");
  return response.data;
};

export const getSalesForecast = async (months = 3) => {
  const response = await api.get("/ai/forecast", {
    params: { months }
  });

  return response.data;
};

export const getCustomerChurn = async () => {
  const response = await api.get("/ai/churn");
  return response.data;
};

export const getProductDemand = async (months = 3) => {
  const response = await api.get("/ai/demand", {
    params: { months }
  });

  return response.data;
};

export const getAIRecommendations = async () => {
  const response = await api.get("/ai/recommendations");
  return response.data;
};