import { useState, useEffect } from "react";

import {
    User,
    ShieldCheck,
    Settings as SettingsIcon,
    Lock,
    Eye,
    EyeOff,
    Link2,
    X,
    Mail,
    AlertCircle,
    LoaderCircle
} from "lucide-react";

import {
    getAccountDetails,
    startGoogleLink,
    cancelGoogleLink
} from "../services/settingsService";

import "../styles/Settings.css";

export default function Settings() {

    const [account, setAccount] = useState(null);
    const [loading, setLoading] = useState(true);
    const [processing, setProcessing] = useState(false);

    const [showLinkForm, setShowLinkForm] = useState(false);
    const [showPassword, setShowPassword] = useState(false);

    const [password, setPassword] = useState("");
    const [error, setError] = useState("");

    useEffect(() => {

        loadAccount();

    }, []);

    const loadAccount = async () => {

        try {

            setLoading(true);
            setError("");

            const data = await getAccountDetails();

            setAccount(data);

        } catch {

            setError("Unable to load account details.");

        } finally {

            setLoading(false);
        }
    };

    const handleGoogleLink = async (event) => {

        event.preventDefault();

        setError("");

        if (!password.trim()) {

            setError("Please enter your current password.");
            return;
        }

        try {

            setProcessing(true);

            const response = await startGoogleLink(password);

            setPassword("");

            const expectedUrl =
                "http://localhost:8080/oauth2/authorization/google?link=true";

            if (response.authorizationUrl !== expectedUrl) {

                throw new Error("Invalid authorization URL.");
            }

            window.location.assign(expectedUrl);

        } catch (err) {

            setError(
                err.response?.data?.message ||
                err.message ||
                "Unable to link Google account."
            );

        } finally {

            setProcessing(false);
        }
    };

    const handleCancel = async () => {

        try {

            setProcessing(true);

            await cancelGoogleLink();

            setShowLinkForm(false);
            setShowPassword(false);
            setPassword("");
            setError("");

        } catch {

            setError("Unable to cancel. Please try again.");

        } finally {

            setProcessing(false);
        }
    };

    const googleLinked =
        account?.provider === "GOOGLE" ||
        account?.provider === "BOTH" ||
        account?.googleLinked === true;

    const statusKnown =
        typeof account?.googleLinked === "boolean" ||
        ["LOCAL", "GOOGLE", "BOTH"].includes(account?.provider);

    if (loading) {

        return (

            <div className="settings-loading">

                <LoaderCircle className="settings-spinner" />

                <p>Loading account settings...</p>

            </div>
        );
    }

    return (

        <div className="settings-page">

            <div className="settings-header">

                <SettingsIcon size={30} />

                <div>

                    <h1>Settings</h1>

                    <p>
                        Manage your Client Sphere account
                        and security preferences.
                    </p>

                </div>

            </div>

            {error && (

                <div className="settings-error" role="alert">

                    <AlertCircle size={20} />

                    <span>{error}</span>

                </div>

            )}

            {/* Profile Section */}

            <section className="settings-card">

                <div className="settings-card-heading">

                    <User size={23} />

                    <h2>My Profile</h2>

                </div>

                <div className="settings-profile">

                    <div className="settings-avatar">

                        {account?.email
                            ?.charAt(0)
                            .toUpperCase() || "U"}

                    </div>

                    <div>

                        <h3>
                            {account?.fullName || "Client Sphere User"}
                        </h3>

                        <p>{account?.email || "Unavailable"}</p>

                    </div>

                </div>

                <div className="settings-field">

                    <label>Email Address</label>

                    <div className="settings-input-group">

                        <Mail size={18} />

                        <input
                            type="email"
                            value={account?.email || ""}
                            readOnly
                        />

                    </div>

                </div>

            </section>

            {/* Connected Accounts */}

            <section className="settings-card">

                <div className="settings-card-heading">

                    <Link2 size={23} />

                    <h2>Connected Accounts</h2>

                </div>

                <p className="settings-description">

                    Connect your Google account to sign in
                    without entering your password.

                </p>

                <div className="settings-google-row">

                    <div className="settings-google-info">

                        <span className="settings-google-logo">
                            G
                        </span>

                        <div>

                            <h3>Google Account</h3>

                            <p>
                                {googleLinked
                                    ? "Google account connected"
                                    : statusKnown
                                        ? "Not connected"
                                        : "Connection status unavailable"}
                            </p>

                        </div>

                    </div>

                    {googleLinked ? (

                        <span className="settings-connected">

                            Connected

                        </span>

                    ) : (

                        <button
                            className="settings-link-button"
                            disabled={!account || processing}
                            onClick={() => {
                                setError("");
                                setShowLinkForm(true);
                            }}
                        >

                            <Link2 size={17} />

                            Link Google

                        </button>

                    )}

                </div>

                {showLinkForm && !googleLinked && (

                    <form
                        className="settings-link-form"
                        onSubmit={handleGoogleLink}
                    >

                        <div className="settings-form-heading">

                            <h3>Confirm Your Password</h3>

                            <button
                                type="button"
                                className="settings-close-button"
                                aria-label="Cancel account linking"
                                disabled={processing}
                                onClick={handleCancel}
                            >

                                <X size={20} />

                            </button>

                        </div>

                        <p>

                            Enter your existing Client Sphere
                            password to securely connect Google.

                        </p>

                        <label htmlFor="link-password">
                            Current Password
                        </label>

                        <div className="settings-input-group">

                            <Lock size={18} />

                            <input
                                id="link-password"
                                type={showPassword
                                    ? "text"
                                    : "password"}
                                placeholder="Enter current password"
                                value={password}
                                onChange={(e) =>
                                    setPassword(e.target.value)}
                                autoComplete="current-password"
                                required
                                disabled={processing}
                            />

                            <button
                                type="button"
                                className="settings-eye-button"
                                aria-label={showPassword
                                    ? "Hide password"
                                    : "Show password"}
                                onClick={() =>
                                    setShowPassword(!showPassword)}
                            >

                                {showPassword
                                    ? <EyeOff size={19} />
                                    : <Eye size={19} />}

                            </button>

                        </div>

                        <div className="settings-form-actions">

                            <button
                                type="button"
                                className="settings-cancel-button"
                                onClick={handleCancel}
                                disabled={processing}
                            >

                                Cancel

                            </button>

                            <button
                                type="submit"
                                className="settings-primary-button"
                                disabled={processing}
                            >

                                {processing
                                    ? "Verifying..."
                                    : "Verify & Continue"}

                            </button>

                        </div>

                    </form>

                )}

            </section>

            {/* Security Section */}

            <section className="settings-card">

                <div className="settings-card-heading">

                    <ShieldCheck size={23} />

                    <h2>Password & Security</h2>

                </div>

                <div className="settings-security-item">

                    <Lock size={22} />

                    <div>

                        <h3>Account Password</h3>

                        <p>
                            Password management and recovery.
                        </p>

                    </div>

                    <button
                        className="settings-secondary-button"
                        disabled
                    >

                        Coming Soon

                    </button>

                </div>

            </section>

        </div>
    );
}