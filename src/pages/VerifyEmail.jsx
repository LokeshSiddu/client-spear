import { useState, useEffect, useRef } from "react";
import { useNavigate } from "react-router-dom";
import "../styles/VerifyEmail.css";

import {
    MailCheck,
    Layers,
    ArrowLeft,
    ShieldCheck,
    RefreshCw
} from "lucide-react";

import {
    getCurrentUser,
    verifyEmailOtp,
    resendOtp
} from "../services/authService";

export default function VerifyEmail() {

    const navigate = useNavigate();

    const [email, setEmail] = useState("");
    const [otp, setOtp] = useState(
        Array(6).fill("")
    );

    const [loading, setLoading] = useState(true);
    const [busy, setBusy] = useState(false);
    const [error, setError] = useState("");
    const [success, setSuccess] = useState("");
    const [countdown, setCountdown] = useState(0);
    const [verified, setVerified] = useState(false);

    const inputRefs = useRef([]);

    // Load authenticated account

    useEffect(() => {

        const loadUser = async () => {

            try {

                const user = await getCurrentUser();

                setEmail(user.email);

                if (user.emailVerified) {
                    setVerified(true);
                }

            } catch (err) {

                if (err.response?.status === 401) {

                    navigate("/login", {
                        replace: true
                    });

                } else {

                    setError(
                        "Unable to load account details."
                    );
                }

            } finally {

                setLoading(false);
            }
        };

        loadUser();

    }, [navigate]);

    // Resend countdown timer

    useEffect(() => {

        if (countdown <= 0) return;

        const timer = setTimeout(() => {

            setCountdown(value => value - 1);

        }, 1000);

        return () => clearTimeout(timer);

    }, [countdown]);

    // Handle OTP input

    const handleChange = (value, index) => {

        if (!/^\d?$/.test(value)) return;

        const updatedOtp = [...otp];

        updatedOtp[index] = value;

        setOtp(updatedOtp);
        setError("");

        if (value && index < 5) {

            inputRefs.current[index + 1]?.focus();
        }
    };

    // Handle backspace

    const handleKeyDown = (event, index) => {

        if (
            event.key === "Backspace" &&
            !otp[index] &&
            index > 0
        ) {

            inputRefs.current[index - 1]?.focus();
        }
    };

    // Allow pasting complete OTP

    const handlePaste = (event) => {

        event.preventDefault();

        const pasted = event.clipboardData
            .getData("text")
            .trim();

        if (!/^\d{6}$/.test(pasted)) {

            setError(
                "Please enter a valid six-digit OTP."
            );

            return;
        }

        setOtp(pasted.split(""));
        setError("");

        inputRefs.current[5]?.focus();
    };

    // Verify OTP

    const handleVerify = async (event) => {

        event.preventDefault();

        if (busy || !email || verified) return;

        const code = otp.join("");

        if (!/^\d{6}$/.test(code)) {

            setError("Enter all six OTP digits.");

            return;
        }

        setBusy(true);
        setError("");
        setSuccess("");

        try {

            const currentUser = await getCurrentUser();

if (
    !currentUser.email ||
    currentUser.email.trim().toLowerCase() !==
    email.trim().toLowerCase()
) {
    setError("Your login session has changed. Please sign in again.");
    return;
}

const response = await verifyEmailOtp(
    currentUser.email,
    code
);

            if (response.emailVerified === true) {

                setVerified(true);

                setSuccess(
                    "Email verified successfully!"
                );

            } else {

                setError(
                    "Email verification failed."
                );
            }

        } catch (err) {

            setError(
                err.response?.data?.message ||
                "Invalid or expired OTP."
            );

        } finally {

            setBusy(false);
        }
    };

    // Resend OTP

    const handleResend = async () => {

        if (
            countdown > 0 ||
            busy ||
            !email ||
            verified
        ) return;

        setBusy(true);
        setError("");
        setSuccess("");

        try {

            const currentUser = await getCurrentUser();

if (
    !currentUser.email ||
    currentUser.email.trim().toLowerCase() !==
    email.trim().toLowerCase()
) {
    setError("Your login session has changed. Please sign in again.");
    return;
}

const response = await resendOtp(currentUser.email);

            if (response.emailVerified === true) {

                setVerified(true);

                return;
            }

            setSuccess(
                "A new OTP has been sent to your email."
            );

            setCountdown(
                response.resendAfter || 60
            );

            setOtp(Array(6).fill(""));

        } catch (err) {

            setError(
                err.response?.data?.message ||
                "Unable to resend OTP. Try again."
            );

        } finally {

            setBusy(false);
        }
    };

    if (loading) {

        return <div>Loading account details...</div>;
    }

    return (

        <div className="verify-page">

            <div className="verify-card">

                <div className="verify-brand">

                    <Layers size={32} />

                    <h2>CLIENT SPHERE</h2>

                    <p>
                        Customer Relationship Management
                    </p>

                </div>

                <div className="verify-icon">

                    {verified
                        ? <ShieldCheck size={40} />
                        : <MailCheck size={40} />
                    }

                </div>

                <h1>
                    {verified
                        ? "Email Verified"
                        : "Verify Your Email"
                    }
                </h1>

                <p className="verify-description">

                    {verified
                        ? "Please sign in again to activate full account access."
                        : "Enter the six-digit verification code sent to:"
                    }

                </p>

                <p className="verify-email">
                    {email}
                </p>

                {error && (

                    <div
                        className="verify-error"
                        role="alert"
                    >
                        {error}
                    </div>
                )}

                {success && (

                    <div
                        className="verify-success"
                        role="status"
                    >
                        {success}
                    </div>
                )}

                {!verified && (

                    <form onSubmit={handleVerify}>

                        <div className="otp-inputs">

                            {otp.map((digit, index) => (

                                <input

                                    key={index}

                                    ref={element => {
                                        inputRefs.current[index] =
                                            element;
                                    }}

                                    type="text"

                                    inputMode="numeric"

                                    autoComplete={
                                        index === 0
                                            ? "one-time-code"
                                            : "off"
                                    }

                                    aria-label={
                                        `OTP digit ${index + 1}`
                                    }

                                    maxLength={1}

                                    value={digit}

                                    disabled={busy || !email}

                                    onChange={event =>
                                        handleChange(
                                            event.target.value,
                                            index
                                        )
                                    }

                                    onKeyDown={event =>
                                        handleKeyDown(
                                            event,
                                            index
                                        )
                                    }

                                    onPaste={handlePaste}

                                />

                            ))}

                        </div>

                        <button

                            type="submit"

                            className="verify-button"

                            disabled={
                                busy ||
                                !email ||
                                otp.join("").length !== 6
                            }

                        >

                            {busy
                                ? "Please wait..."
                                : "Verify Email"
                            }

                        </button>

                    </form>

                )}

                {!verified && (

                    <div className="resend-section">

                        <p>Didn't receive the code?</p>

                        <button

                            type="button"

                            className="resend-button"

                            onClick={handleResend}

                            disabled={
                                countdown > 0 ||
                                busy ||
                                !email
                            }

                        >

                            <RefreshCw size={16} />

                            {countdown > 0
                                ? `Resend in ${countdown}s`
                                : "Resend OTP"
                            }

                        </button>

                        <p className="expiry-text">

                            OTP expires in 5 minutes.

                        </p>

                    </div>

                )}

                <button

                    type="button"

                    className="back-login"

                    onClick={() =>
                        navigate("/login", {
                            replace: true
                        })
                    }

                >

                    <ArrowLeft size={18} />

                    {verified
                        ? "Sign In Again"
                        : "Back to Login"
                    }

                </button>

                <div className="verify-footer">

                    <ShieldCheck size={16} />

                    Secure email verification

                </div>

            </div>

        </div>
    );
}