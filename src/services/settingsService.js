import api from "./api";

export const getAccountDetails = async () => {
    const response = await api.get("/auth/me");
    return response.data;
};

export const startGoogleLink = async (password) => {
    const csrfResponse = await api.get("/auth/csrf");

    const { token, headerName } = csrfResponse.data;

    const response = await api.post(
        "/auth/google/link/start",
        { password },
        {
            headers: {
                [headerName]: token
            }
        }
    );

    return response.data;
};

export const cancelGoogleLink = async () => {
    const csrfResponse = await api.get("/auth/csrf");

    const { token, headerName } = csrfResponse.data;

    const response = await api.post(
        "/auth/google/link/cancel",
        {},
        {
            headers: {
                [headerName]: token
            }
        }
    );

    return response.data;
};