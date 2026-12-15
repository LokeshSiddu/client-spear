import {
    createContext,
    useContext,
    useState,
    useEffect
} from "react";

import {
    loginUser,
    registerUser,
    getCurrentUser
} from "../services/authService";

const AuthContext = createContext(null);

export function AuthProvider({ children }) {

    const [user, setUser] = useState(null);
    const [loading, setLoading] = useState(true);
    const [error, setError] = useState(null);

    // Check existing login session

    useEffect(() => {

        const checkSession = async () => {

            try {

                const data = await getCurrentUser();

                setUser(data);
                setError(null);

            } catch (err) {

                setUser(null);

                if (err.response?.status !== 401) {

                    setError(
                        "Unable to verify login session"
                    );
                }

            } finally {

                setLoading(false);
            }
        };

        checkSession();

    }, []);

    // Register a new user

    const register = async (userData) => {

        return await registerUser(userData);
    };

    // Login existing user

    const login = async (userData) => {

        await loginUser(userData);

        const data = await getCurrentUser();

        setUser(data);
        setError(null);

        return data;
    };

    // Authentication status

    const isAuthenticated = !!user;

    // Email verification status

    const isEmailVerified =
        user?.emailVerified === true;

    // Check whether OTP verification is required

    const verificationRequired =
        isAuthenticated && !isEmailVerified;

    return (

        <AuthContext.Provider
            value={{
                user,
                loading,
                error,
                register,
                login,
                isAuthenticated,
                isEmailVerified,
                verificationRequired
            }}
        >

            {children}

        </AuthContext.Provider>
    );
}

export function useAuth() {

    const context = useContext(AuthContext);

    if (!context) {

        throw new Error(
            "useAuth must be used inside AuthProvider"
        );
    }

    return context;
}