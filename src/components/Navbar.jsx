
import { CircleUserRound } from "lucide-react";
import { useAuth } from "../context/AuthContext";

export default function Navbar({ activePage }) {

    const { user } = useAuth();

    return (

        <header className="crm-navbar">

            <div className="navbar-title">

                <h2>{activePage}</h2>

                <p>Customer Relationship Management</p>

            </div>

            <div className="navbar-right">

                <div className="profile-section">

                    <CircleUserRound size={36} />

                    <div>
                        <h4>My Account</h4>
                        <p>{user?.email}</p>
                    </div>

                </div>

            </div>

        </header>
    );
}
