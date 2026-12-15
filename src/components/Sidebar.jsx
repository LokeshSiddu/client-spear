
import {
    LayoutDashboard,
    Users,
    UserPlus,
    ShoppingCart,
    BarChart3,
    Brain,
    FileText,
    Settings,
    Layers,
    UploadCloud,
} from "lucide-react";

export default function Sidebar({ activePage, setActivePage }) {

    const menuItems = [
        { name: "Dashboard", icon: LayoutDashboard },
        { name: "Customers", icon: Users },
        { name: "Leads", icon: UserPlus },
        { name: "Sales", icon: ShoppingCart },
        { name: "Import Data", icon: UploadCloud },
        { name: "Analytics", icon: BarChart3 },
        { name: "AI Insights", icon: Brain },
        { name: "Reports", icon: FileText },
        { name: "Settings", icon: Settings }
    ];

    return (

        <aside className="crm-sidebar">

            <div className="sidebar-logo">

                <Layers size={30} />

                <div>
                    <h2>CLIENT SPHERE</h2>
                    <p>CRM SYSTEM</p>
                </div>

            </div>

            <p className="menu-heading">WORKSPACE</p>

            <nav className="sidebar-menu">

                {menuItems.map((item) => {

                    const Icon = item.icon;

                    return (

                        <button
                            key={item.name}
                            className={
                                activePage === item.name
                                ? "menu-item active"
                                : "menu-item"
                            }
                            onClick={() => setActivePage(item.name)}
                        >

                            <Icon size={20} />

                            <span>{item.name}</span>

                        </button>

                    );
                })}

            </nav>

            <div className="sidebar-footer">
                <p>Client Sphere CRM</p>
                <small>Version 1.0</small>
            </div>

        </aside>
    );
}
