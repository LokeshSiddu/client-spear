import Settings from "./Settings";
import Reports from "./Reports";
import AIInsights from "./AIInsights";
import Analytics from "./Analytics";
import RevenueOverview from "../components/RevenueOverview";
import Sales from "./Sales";
import Leads from "./Leads";
import { useState, useEffect } from "react";
import ImportData from "./ImportData";
import {
  Users,
  UserCheck,
  UserPlus,
  UserMinus,
  TrendingUp,
  BrainCircuit
} from "lucide-react";

import Sidebar from "../components/Sidebar";
import Navbar from "../components/Navbar";
import Customers from "./Customers";

import {
  getCustomerStats,
  getCustomers
} from "../services/customerService";

import "../styles/Dashboard.css";

export default function Dashboard() {

  const [activePage, setActivePage] = useState("Dashboard");
  const [customerStats, setCustomerStats] = useState(null);
  const [recentCustomers, setRecentCustomers] = useState([]);
  const [error, setError] = useState("");

  useEffect(() => {

    if (activePage !== "Dashboard") return;

    const loadDashboard = async () => {
      setError("");

      try {

        const [statistics, customers] = await Promise.all([
          getCustomerStats(),
          getCustomers()
        ]);

        setCustomerStats(statistics);
        setRecentCustomers(customers.slice(0, 5));

      } catch (err) {
        setError("Unable to load dashboard data.");
      }
    };

    loadDashboard();

  }, [activePage]);

  const stats = [
    {
      title: "Total Customers",
      value: customerStats?.totalCustomers,
      icon: Users,
      color: "#2563eb",
      background: "#dbeafe"
    },
    {
      title: "Active Customers",
      value: customerStats?.activeCustomers,
      icon: UserCheck,
      color: "#16a34a",
      background: "#dcfce7"
    },
    {
      title: "New Customers",
      value: customerStats?.newCustomers,
      icon: UserPlus,
      color: "#9333ea",
      background: "#f3e8ff"
    },
    {
      title: "Inactive Customers",
      value: customerStats?.inactiveCustomers,
      icon: UserMinus,
      color: "#ea580c",
      background: "#ffedd5"
    }
  ];

  const total = customerStats?.totalCustomers || 0;
  const active = customerStats?.activeCustomers || 0;
  const newCustomers = customerStats?.newCustomers || 0;
  const inactive = customerStats?.inactiveCustomers || 0;

  const percentage = (value) => {
    return total > 0
      ? Math.round((value / total) * 100)
      : 0;
  };

  const activeAngle = total > 0
    ? (active / total) * 360
    : 0;

  const newAngle = total > 0
    ? (newCustomers / total) * 360
    : 0;

  return (

    <div className="crm-layout">

      <Sidebar
        activePage={activePage}
        setActivePage={setActivePage}
      />

      <main className="crm-main">

        <Navbar activePage={activePage} />

        <div className="dashboard-content">

          {activePage === "Dashboard" ? (

            <>

              <section className="welcome-section">
                <h1>Welcome to Client Sphere</h1>

                <p>
                  Manage customer relationships and grow
                  your business with data-driven insights.
                </p>
              </section>

              {error && (
                <p style={{ color: "#dc2626" }}>
                  {error}
                </p>
              )}

              <div className="stats-grid">

                {stats.map((item) => {

                  const Icon = item.icon;

                  return (

                    <div
                      className="stat-card"
                      key={item.title}
                    >

                      <div
                        className="stat-icon"
                        style={{
                          background: item.background,
                          color: item.color
                        }}
                      >
                        <Icon size={24} />
                      </div>

                      <p>{item.title}</p>

                      <h2>{item.value ?? "—"}</h2>

                    </div>

                  );

                })}

              </div>

              <div className="dashboard-grid">

                <section className="dashboard-card">

                  <h2>Customer Distribution</h2>

                  <div className="distribution-layout">

                    <div
                      className="customer-donut"
                      style={{
                        background: total > 0
                          ? `conic-gradient(
                              #16a34a 0deg ${activeAngle}deg,
                              #9333ea ${activeAngle}deg
                              ${activeAngle + newAngle}deg,
                              #ea580c ${activeAngle + newAngle}deg
                              360deg
                            )`
                          : "#e2e8f0"
                      }}
                    >

                      <div className="donut-center">
                        <h2>
                          {customerStats ? total : "—"}
                        </h2>
                        <span>Customers</span>
                      </div>

                    </div>

                    <div className="distribution-legend">

                      <p>
                        <span className="legend-dot active-dot" />
                        Active: {percentage(active)}%
                      </p>

                      <p>
                        <span className="legend-dot new-dot" />
                        New: {percentage(newCustomers)}%
                      </p>

                      <p>
                        <span className="legend-dot inactive-dot" />
                        Inactive: {percentage(inactive)}%
                      </p>

                    </div>

                  </div>

                </section>

                <section className="dashboard-card">

                  <h2>Recent Customers</h2>

                  {recentCustomers.length === 0 ? (

                    <p>No customer records to display.</p>

                  ) : (

                    recentCustomers.map(customer => (

                      <div
                        className="recent-customer-row"
                        key={customer.id}
                      >

                        <div className="recent-avatar">
                          {customer.fullName.charAt(0).toUpperCase()}
                        </div>

                        <div className="recent-customer-info">
                          <strong>{customer.fullName}</strong>
                          <p>{customer.company || "Individual"}</p>
                        </div>

                        <span className={
                          `recent-status ${customer.status.toLowerCase()}`
                        }>
                          {customer.status}
                        </span>

                      </div>

                    ))

                  )}

                  <button
                    className="view-customers-btn"
                    onClick={() => setActivePage("Customers")}
                  >
                    View All Customers
                  </button>

                </section>

              </div>

              <section className="dashboard-card">

                <h2>
                  <TrendingUp size={22} />
                  Sales Performance
                </h2>

                <p>
                  Revenue and sales growth will appear
                  after the Sales Management module
                  is connected.
                </p>

              </section>

              <section className="dashboard-card">

                <h2>
                  <BrainCircuit size={22} />
                  AI Business Insights
                </h2>

                <p>
                  AI-powered predictions and recommendations
                  will be available after integrating
                  historical sales data and machine learning.
                </p>

              </section>
              <RevenueOverview />

            </>

          ) : activePage === "Customers" ? (
  <Customers />
) : activePage === "Leads" ? (
  <Leads />
) : activePage === "Sales" ? (
  <Sales />
) : activePage === "Import Data" ? (
  <ImportData />
) : activePage === "Analytics" ? (
  <Analytics />
) : activePage === "AI Insights" ? (
  <AIInsights />
) : activePage === "Reports" ? (
  <Reports />
) : activePage === "Settings" ? (
    <Settings />
) : (

            <section className="dashboard-card">

              <h1>{activePage}</h1>

              <p>
                This module will be developed
                in the upcoming phases.
              </p>

            </section>

          )}

        </div>

      </main>

    </div>

  );

}