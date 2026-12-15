import api from "./api";

// Get CSRF security token

export const getCsrfToken = async () => {
    const response = await api.get("/auth/csrf");
    return response.data;
};

// Register new user

export const registerUser = async (userData) => {

    const csrf = await getCsrfToken();

    const response = await api.post(
        "/auth/register",
        userData,
        {
            headers: {
                [csrf.headerName]: csrf.token
            }
        }
    );

    return response.data;
};

// Login existing user

export const loginUser = async (userData) => {

    const csrf = await getCsrfToken();

    const response = await api.post(
        "/auth/login",
        userData,
        {
            headers: {
                [csrf.headerName]: csrf.token
            }
        }
    );

    return response.data;
};

// Get current user

export const getCurrentUser = async () => {

    const response = await api.get("/auth/me");

    return response.data;
};

// Verify email OTP

export const verifyEmailOtp = async (email, otp) => {

    const csrf = await getCsrfToken();

    const response = await api.post(
        "/auth/verify-email",
        {
            email: email.trim().toLowerCase(),
            otp: String(otp).trim()
        },
        {
            headers: {
                [csrf.headerName]: csrf.token
            }
        }
    );

    return response.data;
};

// Resend OTP

export const resendOtp = async (email) => {

    const csrf = await getCsrfToken();

    const response = await api.post(
        "/auth/resend-otp",
        {
            email: email.trim().toLowerCase()
        },
        {
            headers: {
                [csrf.headerName]: csrf.token
            }
        }
    );

    return response.data;
};