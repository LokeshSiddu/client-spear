import { useEffect, useState } from "react";

import {
  IndianRupee,
  Wallet,
  Clock,
  ShoppingCart,
  TrendingUp,
  Users,
} from "lucide-react";

import {
  BarChart,
  Bar,
  LineChart,
  Line,
  PieChart,
  Pie,
  Cell,
  XAxis,
  YAxis,
  CartesianGrid,
  Tooltip,
  ResponsiveContainer,
} from "recharts";

import {
  getSaleStats,
  getYearlySales,
  getMonthlySales,
  getCategoryWiseSales,
  getTopCustomers,
} from "../services/saleService";

import "../styles/RevenueOverview.css";

const money = (value) =>
  Number(value || 0).toLocaleString("en-IN", {
    style: "currency",
    currency: "INR",
    maximumFractionDigits: 2,
  });

const months = [
  "Jan", "Feb", "Mar", "Apr",
  "May", "Jun", "Jul", "Aug",
  "Sep", "Oct", "Nov", "Dec",
];

const colors = [
  "#2563eb",
  "#16a34a",
  "#9333ea",
  "#f59e0b",
  "#ec4899",
  "#0891b2",
];

const currentYear = new Date().getFullYear();

export default function RevenueOverview() {
  const [stats, setStats] = useState(null);
  const [yearly, setYearly] = useState([]);
  const [monthly, setMonthly] = useState([]);
  const [categories, setCategories] = useState([]);
  const [customers, setCustomers] = useState([]);

  const [selectedYear, setSelectedYear] =
    useState(currentYear);

  const [loading, setLoading] = useState(true);
  const [monthlyLoading, setMonthlyLoading] =
    useState(true);

  const [error, setError] = useState("");
  const [monthlyError, setMonthlyError] =
    useState("");

  useEffect(() => {
    let active = true;

    const loadDashboard = async () => {
      try {
        const [
          statsData,
          yearlyData,
          categoryData,
          customerData,
        ] = await Promise.all([
          getSaleStats(),
          getYearlySales(),
          getCategoryWiseSales(),
          getTopCustomers(),
        ]);

        if (!active) return;

        setStats(statsData);

        setYearly(
          yearlyData.map((item) => ({
            year: String(item.year),
            revenue: Number(item.revenue),
          }))
        );

        setCategories(
          categoryData.map((item) => ({
            name: item.category,
            value: Number(item.revenue),
          }))
        );

        setCustomers(customerData);
        setError("");
      } catch (err) {
        if (active) {
          setError(
            "Unable to load revenue information."
          );
        }
      } finally {
        if (active) setLoading(false);
      }
    };

    loadDashboard();

    return () => {
      active = false;
    };
  }, []);

  useEffect(() => {
    let active = true;

    const loadMonthly = async () => {
      setMonthlyLoading(true);
      setMonthlyError("");

      try {
        const data =
          await getMonthlySales(selectedYear);

        if (!active) return;

        setMonthly(
          data.map((item) => ({
            month: months[item.month - 1],
            revenue: Number(item.revenue),
          }))
        );
      } catch (err) {
        if (active) {
          setMonthly([]);
          setMonthlyError(
            "Unable to load monthly sales."
          );
        }
      } finally {
        if (active) setMonthlyLoading(false);
      }
    };

    loadMonthly();

    return () => {
      active = false;
    };
  }, [selectedYear]);

  const yearOptions = [
    ...new Set([
      currentYear,
      ...yearly.map((item) => Number(item.year)),
    ]),
  ].sort((a, b) => b - a);

  const totalRevenue =
    Number(stats?.totalRevenue || 0);

  const received =
    Number(stats?.totalPaidAmount || 0);

  const pending =
    Number(stats?.totalPendingAmount || 0);

  const collectionRate =
    totalRevenue > 0
      ? ((received / totalRevenue) * 100).toFixed(1)
      : "0.0";

  const paymentData = [
    {
      name: "Received",
      value: received,
      color: "#16a34a",
    },
    {
      name: "Pending",
      value: pending,
      color: "#f59e0b",
    },
  ];

  const cards = [
    {
      title: "Total Revenue",
      value: money(totalRevenue),
      icon: IndianRupee,
      color: "blue",
    },
    {
      title: "Received Payments",
      value: money(received),
      icon: Wallet,
      color: "green",
    },
    {
      title: "Pending Payments",
      value: money(pending),
      icon: Clock,
      color: "orange",
    },
    {
      title: "Total Sales",
      value: stats?.totalSales || 0,
      icon: ShoppingCart,
      color: "purple",
    },
  ];

  const sortedYears = [...yearly].sort(
    (a, b) => Number(a.year) - Number(b.year)
  );

  const latest = sortedYears.at(-1);
  const previous = sortedYears.at(-2);

  const growth =
    latest &&
    previous &&
    previous.revenue > 0 &&
    Number(latest.year) - Number(previous.year) === 1
      ? (
          ((latest.revenue - previous.revenue) /
            previous.revenue) *
          100
        ).toFixed(1)
      : null;

  if (loading) {
    return (
      <div className="revenue-card">
        Loading business performance...
      </div>
    );
  }

  if (error) {
    return (
      <div className="revenue-error">
        {error}
      </div>
    );
  }

  return (
    <section className="revenue-overview">
      <div className="revenue-heading">
        <h2>Business Performance</h2>
        <p>
          Monitor revenue, payments and customer value.
        </p>
      </div>

      <div className="revenue-stats">
        {cards.map((card) => (
          <div
            className="revenue-stat-card"
            key={card.title}
          >
            <div
              className={`revenue-icon ${card.color}`}
            >
              <card.icon size={24} />
            </div>

            <p>{card.title}</p>
            <h2>{card.value}</h2>
          </div>
        ))}
      </div>

      <div className="revenue-highlights">
        <div className="revenue-highlight">
          <span>This Month's Revenue</span>
          <h2>{money(stats?.monthlyRevenue)}</h2>
        </div>

        <div className="revenue-highlight">
          <span>This Year's Revenue</span>
          <h2>{money(stats?.yearlyRevenue)}</h2>
        </div>

        <div className="revenue-highlight">
          <span>Payment Collection Rate</span>
          <h2>{collectionRate}%</h2>
        </div>

        <div className="revenue-highlight">
          <span>Recorded Annual Revenue Change</span>

          <h2
            style={{
              color:
                growth !== null && Number(growth) < 0
                  ? "#dc2626"
                  : "#16a34a",
            }}
          >
            {growth === null
              ? "—"
              : `${Number(growth) > 0 ? "+" : ""}${growth}%`}
          </h2>

          {growth !== null && (
            <small>
              {previous.year} to {latest.year}
              {Number(latest.year) === currentYear
                ? " (year to date)"
                : ""}
            </small>
          )}
        </div>
      </div>

      <div className="revenue-grid">
        <div className="revenue-card">
          <div className="revenue-card-heading">
            <h3>Yearly Revenue</h3>
            <TrendingUp size={20} />
          </div>

          <p>Historical business performance</p>

          {yearly.length === 0 ? (
            <div className="revenue-empty">
              No historical sales available.
            </div>
          ) : (
            <ResponsiveContainer
              width="100%"
              height={280}
            >
              <BarChart data={yearly}>
                <CartesianGrid
                  strokeDasharray="3 3"
                  vertical={false}
                />

                <XAxis dataKey="year" />

                <YAxis
                  width={65}
                  tickFormatter={(value) =>
                    `₹${value / 1000}k`
                  }
                />

                <Tooltip
                  formatter={(value) => money(value)}
                />

                <Bar
                  dataKey="revenue"
                  name="Revenue"
                  fill="#2563eb"
                  radius={[6, 6, 0, 0]}
                />
              </BarChart>
            </ResponsiveContainer>
          )}
        </div>

        <div className="revenue-card">
          <div className="revenue-card-heading">
            <h3>Monthly Revenue</h3>

            <select
              value={selectedYear}
              onChange={(e) =>
                setSelectedYear(Number(e.target.value))
              }
            >
              {yearOptions.map((year) => (
                <option key={year} value={year}>
                  {year}
                </option>
              ))}
            </select>
          </div>

          <p>Monthly sales trends</p>

          {monthlyLoading ? (
            <div className="revenue-empty">
              Loading monthly sales...
            </div>
          ) : monthlyError ? (
            <div className="revenue-error">
              {monthlyError}
            </div>
          ) : (
            <ResponsiveContainer
              width="100%"
              height={280}
            >
              <LineChart data={monthly}>
                <CartesianGrid
                  strokeDasharray="3 3"
                  vertical={false}
                />

                <XAxis dataKey="month" />

                <YAxis
                  width={65}
                  tickFormatter={(value) =>
                    `₹${value / 1000}k`
                  }
                />

                <Tooltip
                  formatter={(value) => money(value)}
                />

                <Line
                  type="linear"
                  dataKey="revenue"
                  name="Revenue"
                  stroke="#16a34a"
                  strokeWidth={3}
                  dot={{ r: 4 }}
                />
              </LineChart>
            </ResponsiveContainer>
          )}
        </div>

        <div className="revenue-card">
          <div className="revenue-card-heading">
            <h3>Payment Distribution</h3>
            <Wallet size={20} />
          </div>

          <p>Received and outstanding payments</p>

          {totalRevenue === 0 ? (
            <div className="revenue-empty">
              No payment data available.
            </div>
          ) : (
            <ResponsiveContainer
              width="100%"
              height={240}
            >
              <PieChart>
                <Pie
                  data={paymentData}
                  dataKey="value"
                  nameKey="name"
                  innerRadius={65}
                  outerRadius={95}
                  paddingAngle={2}
                >
                  {paymentData.map((item) => (
                    <Cell
                      key={item.name}
                      fill={item.color}
                    />
                  ))}
                </Pie>

                <Tooltip
                  formatter={(value) => money(value)}
                />
              </PieChart>
            </ResponsiveContainer>
          )}

          {paymentData.map((item) => (
            <div
              className="revenue-legend"
              key={item.name}
            >
              <span
                className="revenue-dot"
                style={{ background: item.color }}
              />

              <span>{item.name}</span>

              <strong>{money(item.value)}</strong>
            </div>
          ))}
        </div>

        <div className="revenue-card">
          <div className="revenue-card-heading">
            <h3>Category-wise Sales</h3>
            <ShoppingCart size={20} />
          </div>

          <p>Revenue by product category</p>

          {categories.length === 0 ? (
            <div className="revenue-empty">
              No category data available.
            </div>
          ) : (
            <ResponsiveContainer
              width="100%"
              height={280}
            >
              <PieChart>
                <Pie
                  data={categories}
                  dataKey="value"
                  nameKey="name"
                  outerRadius={95}
                  labelLine={false}
                  label={({ percent }) =>
                    `${(percent * 100).toFixed(0)}%`
                  }
                >
                  {categories.map((item, index) => (
                    <Cell
                      key={index}
                      fill={
                        colors[index % colors.length]
                      }
                    />
                  ))}
                </Pie>

                <Tooltip
                  formatter={(value) => money(value)}
                />
              </PieChart>
            </ResponsiveContainer>
          )}

          {categories.map((item, index) => (
            <div
              className="revenue-legend"
              key={index}
            >
              <span
                className="revenue-dot"
                style={{
                  background:
                    colors[index % colors.length],
                }}
              />

              <span>{item.name}</span>
              <strong>{money(item.value)}</strong>
            </div>
          ))}
        </div>
      </div>

      <div className="revenue-card">
        <div className="revenue-card-heading">
          <h3>Top Customers</h3>
          <Users size={21} />
        </div>

        <p>Customers ranked by total purchase value</p>

        {customers.length === 0 ? (
          <div className="revenue-empty">
            No customer purchase history available.
          </div>
        ) : (
          <div className="revenue-customers">
            {customers.slice(0, 5).map((customer, index) => {
              const maxValue = Number(
                customers[0]?.purchaseValue || 0
              );

              const width =
                maxValue > 0
                  ? (
                      Number(customer.purchaseValue) /
                      maxValue
                    ) * 100
                  : 0;

              return (
                <div
                  className="revenue-customer"
                  key={customer.customerId}
                >
                  <div className="revenue-rank">
                    {index + 1}
                  </div>

                  <div className="revenue-customer-info">
                    <strong>
                      {customer.customerName}
                    </strong>

                    <div className="revenue-progress">
                      <div
                        style={{ width: `${width}%` }}
                      />
                    </div>
                  </div>

                  <strong>
                    {money(customer.purchaseValue)}
                  </strong>
                </div>
              );
            })}
          </div>
        )}
      </div>
    </section>
  );
}