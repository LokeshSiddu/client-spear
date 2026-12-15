import { useState } from "react";
import { Link, useNavigate, useLocation } from "react-router-dom";
import { Mail, Lock, Eye, EyeOff } from "lucide-react";
import { useAuth } from "../context/AuthContext";
import "../styles/Auth.css";

export default function Login() {

    const navigate = useNavigate();
    const location = useLocation();
    const { login } = useAuth();

    const [form, setForm] = useState({
        email: location.state?.email || "",
        password: ""
    });

    const [showPassword, setShowPassword] = useState(false);
    const [error, setError] = useState("");
    const [loading, setLoading] = useState(false);

    const successMessage = location.state?.message;

    const googleError = new URLSearchParams(
        location.search
    ).get("error");

    const googleErrorMessage =
        googleError === "account_link_required"
            ? "This email is already registered. Please login using your password."
            : googleError === "google"
            ? "Google login failed. Please try again."
            : "";

    const handleChange = (e) => {
        setForm({
            ...form,
            [e.target.name]: e.target.value
        });
    };

    const handleSubmit = async (e) => {

        e.preventDefault();
        setError("");
        setLoading(true);

        try {

            const user = await login({
                email: form.email.trim().toLowerCase(),
                password: form.password
            });

            // Check email verification

            if (user.emailVerified !== true) {

                navigate("/verify-email", {
                    replace: true
                });

            } else {

                navigate("/dashboard", {
                    replace: true
                });

            }

        } catch (err) {

            if (err.response?.status === 401) {

                setError("Invalid email or password");

            } else if (err.response?.status === 403) {

                setError("Access denied. Please try again.");

            } else {

                setError(
                    "Unable to login. Please check the server."
                );

            }

        } finally {

            setLoading(false);

        }
    };

    const handleGoogleLogin = () => {

        window.location.href =
            "http://localhost:8080/oauth2/authorization/google";

    };

    return (

        <div className="auth-container">

            <div className="auth-welcome">

                <h1>CLIENT SPHERE</h1>

                <h2>
                    Customer Relationship Management System
                </h2>

                <p>
                    Manage customers. Strengthen relationships.
                    Discover insights. Grow your business.
                </p>

            </div>

            <div className="auth-panel">

                <div className="auth-card">

                    <h1>Welcome Back</h1>

                    <p>Login to your Client Sphere account</p>

                    {successMessage && !error && !googleErrorMessage && (

                        <div className="success-message">
                            {successMessage}
                        </div>

                    )}

                    {(error || googleErrorMessage) && (

                        <div className="error-message">
                            {error || googleErrorMessage}
                        </div>

                    )}

                    <form onSubmit={handleSubmit}>

                        <label htmlFor="email">
                            Email Address
                        </label>

                        <div className="input-group">

                            <Mail size={20} />

                            <input
                                id="email"
                                type="email"
                                name="email"
                                placeholder="Enter your email"
                                value={form.email}
                                onChange={handleChange}
                                autoComplete="email"
                                required
                            />

                        </div>

                        <label htmlFor="password">
                            Password
                        </label>

                        <div className="input-group">

                            <Lock size={20} />

                            <input
                                id="password"
                                type={showPassword ? "text" : "password"}
                                name="password"
                                placeholder="Enter your password"
                                value={form.password}
                                onChange={handleChange}
                                autoComplete="current-password"
                                required
                            />

                            <button
                                type="button"
                                className="eye-button"
                                aria-label="Toggle password visibility"
                                onClick={() =>
                                    setShowPassword(!showPassword)
                                }
                            >
                                {showPassword ? <EyeOff /> : <Eye />}
                            </button>

                        </div>

                        <button
                            type="submit"
                            className="auth-button"
                            disabled={loading}
                        >
                            {loading ? "Logging in..." : "Login"}
                        </button>

                    </form>

                    <div className="auth-divider">
                        OR
                    </div>

                    <button
                        type="button"
                        className="google-btn"
                        onClick={handleGoogleLogin}
                        disabled={loading}
                    >

                        <img
                            src="https://www.google.com/favicon.ico"
                            alt="Google"
                            width="20"
                            height="20"
                        />

                        Continue with Google

                    </button>

                    <p className="auth-switch">

                        Don't have an account?{" "}

                        <Link to="/register">
                            Register
                        </Link>

                    </p>

                </div>

            </div>

        </div>
    );
}