import { useState } from "react";
import { Link, useNavigate } from "react-router-dom";
import { Eye, EyeOff, User, Mail, Lock } from "lucide-react";
import { useAuth } from "../context/AuthContext";
import "../styles/Auth.css";

export default function Register() {

    const navigate = useNavigate();
    const { register } = useAuth();

    const [form, setForm] = useState({
        name: "",
        email: "",
        password: "",
        confirmPassword: ""
    });

    const [showPassword, setShowPassword] = useState(false);
    const [showConfirm, setShowConfirm] = useState(false);
    const [error, setError] = useState("");
    const [loading, setLoading] = useState(false);

    const handleChange = (e) => {

        setForm({
            ...form,
            [e.target.name]: e.target.value
        });

    };

    const handleSubmit = async (e) => {

        e.preventDefault();
        setError("");

        // Validate full name

        if (!form.name.trim()) {

            setError("Please enter your full name");
            return;

        }

        // Validate password confirmation

        if (form.password !== form.confirmPassword) {

            setError("Passwords do not match");
            return;

        }

        // Minimum password length

        if (form.password.length < 8) {

            setError(
                "Password must contain at least 8 characters"
            );

            return;

        }

        // Maximum BCrypt password size

        if (
            new TextEncoder().encode(form.password).length > 72
        ) {

            setError("Password is too long");
            return;

        }

        setLoading(true);

        try {

            const email = form.email.trim().toLowerCase();

            const response = await register({

                fullName: form.name.trim(),
                email: email,
                password: form.password

            });

            // Display registration and OTP status

            const message = response.otpSent === true

                ? "Registration successful! An OTP has been sent to your email. Please login to verify your account."

                : "Registration successful! Please login and request a verification OTP.";

            navigate("/login", {

                replace: true,

                state: {
                    email: email,
                    message: message
                }

            });

        } catch (err) {

            setError(

                err.response?.data?.message ||
                "Registration failed. Please try again."

            );

        } finally {

            setLoading(false);

        }
    };

    return (

        <div className="auth-container">

            <div className="auth-welcome">

                <h1>CLIENT SPHERE</h1>

                <h2>
                    Customer Relationship Management System
                </h2>

                <p>
                    Build stronger relationships.
                    Understand your customers.
                    Grow your business.
                </p>

            </div>

            <div className="auth-panel">

                <div className="auth-card">

                    <h1>Create Account</h1>

                    <p>Welcome to Client Sphere</p>

                    {error && (

                        <div className="error-message">
                            {error}
                        </div>

                    )}

                    <form onSubmit={handleSubmit}>

                        <label htmlFor="fullName">
                            Full Name
                        </label>

                        <div className="input-group">

                            <User size={20} />

                            <input
                                id="fullName"
                                type="text"
                                name="name"
                                placeholder="Enter your full name"
                                value={form.name}
                                onChange={handleChange}
                                autoComplete="name"
                                required
                            />

                        </div>

                        <label htmlFor="registerEmail">
                            Email Address
                        </label>

                        <div className="input-group">

                            <Mail size={20} />

                            <input
                                id="registerEmail"
                                type="email"
                                name="email"
                                placeholder="Enter your email"
                                value={form.email}
                                onChange={handleChange}
                                autoComplete="email"
                                required
                            />

                        </div>

                        <label htmlFor="registerPassword">
                            Password
                        </label>

                        <div className="input-group">

                            <Lock size={20} />

                            <input
                                id="registerPassword"
                                type={showPassword ? "text" : "password"}
                                name="password"
                                placeholder="Create password"
                                value={form.password}
                                onChange={handleChange}
                                autoComplete="new-password"
                                minLength={8}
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

                        <label htmlFor="confirmPassword">
                            Confirm Password
                        </label>

                        <div className="input-group">

                            <Lock size={20} />

                            <input
                                id="confirmPassword"
                                type={showConfirm ? "text" : "password"}
                                name="confirmPassword"
                                placeholder="Confirm password"
                                value={form.confirmPassword}
                                onChange={handleChange}
                                autoComplete="new-password"
                                required
                            />

                            <button
                                type="button"
                                className="eye-button"
                                aria-label="Toggle confirm password visibility"
                                onClick={() =>
                                    setShowConfirm(!showConfirm)
                                }
                            >
                                {showConfirm ? <EyeOff /> : <Eye />}
                            </button>

                        </div>

                        <button
                            type="submit"
                            className="auth-button"
                            disabled={loading}
                        >
                            {loading
                                ? "Creating Account..."
                                : "Register"}
                        </button>

                    </form>

                    <p className="auth-switch">

                        Already have an account?{" "}

                        <Link to="/login">
                            Login
                        </Link>

                    </p>

                </div>

            </div>

        </div>
    );
}