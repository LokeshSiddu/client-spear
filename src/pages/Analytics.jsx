import CustomerSegments from "../components/CustomerSegments";
import { useEffect, useState } from "react";

import {
  IndianRupee,
  TrendingUp,
  ShoppingCart,
  Users,
  Wallet,
  Clock,
  RefreshCw,
  BarChart3,
  AlertCircle,
  CalendarDays,
} from "lucide-react";

import {
  ResponsiveContainer,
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
  Legend,
} from "recharts";

import { getAnalytics } from "../services/analyticsService";

import "../styles/Analytics.css";

const COLORS = [
  "#2563eb",
  "#16a34a",
  "#9333ea",
  "#f59e0b",
  "#0891b2",
  "#ec4899",
  "#ef4444",
];

const currency = (value) =>
  new Intl.NumberFormat("en-IN", {
    style: "currency",
    currency: "INR",
    maximumFractionDigits: 2,
  }).format(Number(value || 0));

const compactCurrency = (value) =>
  new Intl.NumberFormat("en-IN", {
    notation: "compact",
    style: "currency",
    currency: "INR",
    maximumFractionDigits: 1,
  }).format(Number(value || 0));

const percentage = (value) =>
  value == null
    ? "N/A"
    : `${Number(value).toFixed(2)}%`;

const moneyTooltip = (value, name) => [
  currency(value),
  name,
];

function StatCard({
  title,
  value,
  icon: Icon,
  color,
  description,
}) {
  return (
    <div className="analytics-stat-card">
      <div className={`analytics-icon ${color}`}>
        <Icon size={23} />
      </div>

      <div>
        <p>{title}</p>
        <h2>{value}</h2>
        <span>{description}</span>
      </div>
    </div>
  );
}

function ChartCard({ title, subtitle, children }) {
  return (
    <section className="analytics-chart-card">
      <h3>{title}</h3>
      <p className="analytics-subtitle">
        {subtitle}
      </p>

      <div className="analytics-chart">
        {children}
      </div>
    </section>
  );
}

function EmptyChart() {
  return (
    <div className="analytics-empty">
      <BarChart3 size={35} />
      <p>No sales data available</p>
    </div>
  );
}

export default function Analytics() {
  const currentYear = new Date().getFullYear();

  const [year, setYear] = useState(currentYear);
  const [data, setData] = useState(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");
  const [refresh, setRefresh] = useState(0);

  useEffect(() => {
    let active = true;

    const loadAnalytics = async () => {
      setLoading(true);
      setError("");

      try {
        const result = await getAnalytics(year);

        if (active) {
          setData(result);
        }
      } catch (err) {
        if (!active) return;

        setData(null);

        if (err.response?.status === 401) {
          setError(
            "Your session has expired. Please log in again."
          );
        } else {
          setError(
            "Unable to load analytics. Check the backend server."
          );
        }
      } finally {
        if (active) {
          setLoading(false);
        }
      }
    };

    loadAnalytics();

    return () => {
      active = false;
    };
  }, [year, refresh]);

  const yearlyRevenue = data?.yearlyRevenue || [];
  const monthlyRevenue = data?.monthlyRevenue || [];
  const categoryRevenue = data?.categoryRevenue || [];
  const topCustomers = data?.topCustomers || [];
  const products = data?.bestSellingProducts || [];
  const seasonalSales = data?.seasonalSales || [];
  const acquisition = data?.customerAcquisition || [];

  const years = [
    ...new Set([
      currentYear,
      year,
      ...Array.from(
        { length: 5 },
        (_, i) => currentYear - i
      ),
      ...yearlyRevenue.map((item) => item.year),
    ]),
  ].sort((a, b) => b - a);

  const payments = [
    {
      name: "Received",
      value: Number(data?.receivedPayments || 0),
    },
    {
      name: "Pending",
      value: Number(data?.pendingPayments || 0),
    },
  ].filter((item) => item.value > 0);

  return (
    <div className="analytics-page">

      {/* PAGE HEADER */}

      <div className="analytics-heading">
        <div>
          <h1>Business Analytics</h1>
          <p>
            Analyze historical sales and customer
            purchasing behaviour.
          </p>
        </div>

        <div className="analytics-controls">
          <div className="analytics-year">
            <CalendarDays size={18} />

            <select
              aria-label="Select analytics year"
              value={year}
              onChange={(e) =>
                setYear(Number(e.target.value))
              }
            >
              {years.map((item) => (
                <option key={item} value={item}>
                  {item}
                </option>
              ))}
            </select>
          </div>

          <button
            className="analytics-refresh"
            onClick={() => setRefresh((v) => v + 1)}
            disabled={loading}
          >
            <RefreshCw size={17} />
            Refresh
          </button>
        </div>
      </div>

      {loading ? (
        <div className="analytics-loading">
          <RefreshCw
            size={32}
            className="analytics-spin"
          />
          <p>Analyzing business data...</p>
        </div>
      ) : error ? (
        <div className="analytics-error">
          <AlertCircle size={24} />
          <p>{error}</p>

          <button
            onClick={() => setRefresh((v) => v + 1)}
          >
            Try Again
          </button>
        </div>
      ) : data && (
        <>

          {/* SUMMARY CARDS */}

          <div className="analytics-stats">

            <StatCard
              title="Total Revenue"
              value={currency(data.totalRevenue)}
              icon={IndianRupee}
              color="blue"
              description="All recorded years"
            />

            <StatCard
              title="Revenue Growth"
              value={percentage(data.revenueGrowth)}
              icon={TrendingUp}
              color={
                data.revenueGrowth == null
                  ? "blue"
                  : data.revenueGrowth < 0
                    ? "red"
                    : "green"
              }
              description={`${year} vs ${year - 1}`}
            />

            <StatCard
              title="Total Transactions"
              value={data.totalTransactions}
              icon={ShoppingCart}
              color="purple"
              description="All recorded sales"
            />

            <StatCard
              title="Purchasing Customers"
              value={data.purchasingCustomers}
              icon={Users}
              color="orange"
              description="Customers with recorded sales"
            />

            <StatCard
              title="Received Payments"
              value={currency(data.receivedPayments)}
              icon={Wallet}
              color="green"
              description="Total amount collected"
            />

            <StatCard
              title="Pending Payments"
              value={currency(data.pendingPayments)}
              icon={Clock}
              color="red"
              description="Outstanding payments"
            />

            <StatCard
              title="Average Transaction"
              value={currency(
                data.averageTransactionValue
              )}
              icon={IndianRupee}
              color="blue"
              description="Average sale value"
            />

            <StatCard
              title="Repeat Customer Rate"
              value={percentage(
                data.repeatCustomerRate
              )}
              icon={Users}
              color="purple"
              description={`${data.repeatCustomers} repeat customers`}
            />

          </div>

          {/* YEAR COMPARISON */}

          <section className="analytics-comparison">
            <div>
              <p>{year} Revenue</p>
              <h2>
                {currency(data.currentYearRevenue)}
              </h2>
            </div>

            <div>
              <p>{year - 1} Comparable Revenue</p>
              <h2>
                {currency(data.previousYearRevenue)}
              </h2>
            </div>

            <div>
              <p>Revenue Growth</p>

              <h2
                className={
                  data.revenueGrowth == null
                    ? ""
                    : data.revenueGrowth < 0
                      ? "analytics-negative"
                      : "analytics-positive"
                }
              >
                {percentage(data.revenueGrowth)}
              </h2>
            </div>

            <small>
              {year === currentYear
                ? "Year-to-date comparison with the same period last year."
                : "Full calendar-year comparison."}
            </small>
          </section>

          {/* YEARLY AND MONTHLY CHARTS */}

          <div className="analytics-chart-grid">

            <ChartCard
              title="Yearly Revenue Performance"
              subtitle="Historical sales across recorded years"
            >
              {yearlyRevenue.length ? (
                <ResponsiveContainer
                  width="100%"
                  height="100%"
                >
                  <BarChart data={yearlyRevenue}>
                    <CartesianGrid
                      strokeDasharray="3 3"
                      vertical={false}
                    />

                    <XAxis dataKey="year" />

                    <YAxis
                      tickFormatter={compactCurrency}
                      width={65}
                    />

                    <Tooltip
                      formatter={moneyTooltip}
                    />

                    <Bar
                      dataKey="revenue"
                      name="Revenue"
                      fill="#2563eb"
                      radius={[6, 6, 0, 0]}
                    />
                  </BarChart>
                </ResponsiveContainer>
              ) : <EmptyChart />}
            </ChartCard>

            <ChartCard
              title={`Monthly Sales — ${year}`}
              subtitle="Monthly revenue for the selected year"
            >
              <ResponsiveContainer
                width="100%"
                height="100%"
              >
                <LineChart data={monthlyRevenue}>
                  <CartesianGrid
                    strokeDasharray="3 3"
                    vertical={false}
                  />

                  <XAxis dataKey="monthName" />

                  <YAxis
                    tickFormatter={compactCurrency}
                    width={65}
                  />

                  <Tooltip
                    formatter={moneyTooltip}
                  />

                  <Line
                    type="monotone"
                    dataKey="revenue"
                    name="Revenue"
                    stroke="#16a34a"
                    strokeWidth={3}
                    dot={{ r: 3 }}
                    activeDot={{ r: 6 }}
                  />
                </LineChart>
              </ResponsiveContainer>
            </ChartCard>

            {/* CATEGORY CHART */}

            <ChartCard
              title="Category Revenue"
              subtitle="Revenue contribution by product category"
            >
              {categoryRevenue.some(
                (item) => Number(item.revenue) > 0
              ) ? (
                <ResponsiveContainer
                  width="100%"
                  height="100%"
                >
                  <PieChart>
                    <Pie
                      data={categoryRevenue}
                      dataKey="revenue"
                      nameKey="category"
                      innerRadius="42%"
                      outerRadius="72%"
                      paddingAngle={2}
                    >
                      {categoryRevenue.map(
                        (item, index) => (
                          <Cell
                            key={item.category}
                            fill={
                              COLORS[
                                index % COLORS.length
                              ]
                            }
                          />
                        )
                      )}
                    </Pie>

                    <Tooltip
                      formatter={moneyTooltip}
                    />

                    <Legend />
                  </PieChart>
                </ResponsiveContainer>
              ) : <EmptyChart />}
            </ChartCard>

            {/* PAYMENT CHART */}

            <ChartCard
              title="Payment Analysis"
              subtitle="Received and outstanding payments"
            >
              {payments.length ? (
                <ResponsiveContainer
                  width="100%"
                  height="100%"
                >
                  <PieChart>
                    <Pie
                      data={payments}
                      dataKey="value"
                      nameKey="name"
                      innerRadius="48%"
                      outerRadius="75%"
                      paddingAngle={3}
                    >
                      {payments.map((item) => (
                        <Cell
                          key={item.name}
                          fill={
                            item.name === "Received"
                              ? "#16a34a"
                              : "#f59e0b"
                          }
                        />
                      ))}
                    </Pie>

                    <Tooltip
                      formatter={moneyTooltip}
                    />

                    <Legend />
                  </PieChart>
                </ResponsiveContainer>
              ) : <EmptyChart />}
            </ChartCard>

            {/* SEASONAL SALES */}

            <ChartCard
              title="Seasonal Sales Patterns"
              subtitle="Combined monthly revenue across all years"
            >
              <ResponsiveContainer
                width="100%"
                height="100%"
              >
                <BarChart data={seasonalSales}>
                  <CartesianGrid
                    strokeDasharray="3 3"
                    vertical={false}
                  />

                  <XAxis dataKey="monthName" />

                  <YAxis
                    tickFormatter={compactCurrency}
                    width={65}
                  />

                  <Tooltip
                    formatter={moneyTooltip}
                  />

                  <Bar
                    dataKey="revenue"
                    name="Revenue"
                    fill="#0891b2"
                    radius={[5, 5, 0, 0]}
                  />
                </BarChart>
              </ResponsiveContainer>
            </ChartCard>

            {/* CUSTOMER ACQUISITION */}

            <ChartCard
              title="New Purchasing Customers"
              subtitle="Year of each customer's first recorded purchase"
            >
              {acquisition.length ? (
                <ResponsiveContainer
                  width="100%"
                  height="100%"
                >
                  <BarChart data={acquisition}>
                    <CartesianGrid
                      strokeDasharray="3 3"
                      vertical={false}
                    />

                    <XAxis dataKey="year" />

                    <YAxis allowDecimals={false} />

                    <Tooltip />

                    <Bar
                      dataKey="newPurchasingCustomers"
                      name="New Purchasing Customers"
                      fill="#9333ea"
                      radius={[5, 5, 0, 0]}
                    />
                  </BarChart>
                </ResponsiveContainer>
              ) : <EmptyChart />}
            </ChartCard>

          </div>
          
          <CustomerSegments customers={topCustomers} />

          {/* TOP CUSTOMERS TABLE */}

          <section className="analytics-table-card">
            <h3>Top Customers</h3>

            <p className="analytics-subtitle">
              Customer purchasing behaviour and segmentation
            </p>

            <div className="analytics-table-scroll">
              <table className="analytics-table">
                <thead>
                  <tr>
                    <th>Rank</th>
                    <th>Customer</th>
                    <th>Company</th>
                    <th>Purchases</th>
                    <th>Total Value</th>
                    <th>Average Value</th>
                    <th>Last Purchase</th>
                    <th>Segment</th>
                  </tr>
                </thead>

                <tbody>
                  {topCustomers.length ? (
                    topCustomers.map((customer, i) => (
                      <tr key={customer.customerId}>
                        <td>#{i + 1}</td>
                        <td>{customer.customerName}</td>
                        <td>{customer.company || "—"}</td>
                        <td>{customer.totalPurchases}</td>

                        <td>
                          {currency(
                            customer.totalPurchaseValue
                          )}
                        </td>

                        <td>
                          {currency(
                            customer.averagePurchaseValue
                          )}
                        </td>

                        <td>
                          {customer.lastPurchaseDate || "—"}
                        </td>

                        <td>
                          <span
                            className={`analytics-segment ${
                              customer.segment
                                .toLowerCase()
                                .replace(/\s+/g, "-")
                            }`}
                          >
                            {customer.segment}
                          </span>
                        </td>
                      </tr>
                    ))
                  ) : (
                    <tr>
                      <td colSpan={8}>
                        No customer purchase records found.
                      </td>
                    </tr>
                  )}
                </tbody>
              </table>
            </div>
          </section>

          {/* BEST SELLING PRODUCTS */}

          <section className="analytics-table-card">
            <h3>Best-Selling Products</h3>

            <p className="analytics-subtitle">
              Products ranked by quantity sold
            </p>

            <div className="analytics-table-scroll">
              <table className="analytics-table">
                <thead>
                  <tr>
                    <th>Rank</th>
                    <th>Product Name</th>
                    <th>Quantity Sold</th>
                    <th>Total Revenue</th>
                  </tr>
                </thead>

                <tbody>
                  {products.length ? (
                    products.map((product, i) => (
                      <tr key={product.productName}>
                        <td>#{i + 1}</td>
                        <td>{product.productName}</td>
                        <td>{product.quantitySold}</td>

                        <td>
                          {currency(product.revenue)}
                        </td>
                      </tr>
                    ))
                  ) : (
                    <tr>
                      <td colSpan={4}>
                        No product sales found.
                      </td>
                    </tr>
                  )}
                </tbody>
              </table>
            </div>
          </section>

        </>
      )}

    </div>
  );
}
