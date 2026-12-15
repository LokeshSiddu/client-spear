import { Navigate } from "react-router-dom";
import { useAuth } from "../context/AuthContext";

export default function ProtectedRoute({ children }) {

    const {
        loading,
        error,
        isAuthenticated,
        isEmailVerified
    } = useAuth();

    // Check login session

    if (loading) {

        return (
            <div style={{ padding: "30px" }}>
                Checking authentication...
            </div>
        );
    }

    // Handle authentication errors

    if (error) {

        return (
            <div style={{ padding: "30px" }}>

                <h2>Authentication Error</h2>

                <p>{error}</p>

                <button
                    onClick={() => window.location.reload()}
                >
                    Try Again
                </button>

            </div>
        );
    }

    // User has not logged in

    if (!isAuthenticated) {

        return (
            <Navigate
                to="/login"
                replace
            />
        );
    }

    // Email verification is required

    if (!isEmailVerified) {

        return (
            <Navigate
                to="/verify-email"
                replace
            />
        );
    }

    // Allow verified users

    return children;
}