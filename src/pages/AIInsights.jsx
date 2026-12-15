import { useState, useEffect } from "react";

import {
  BrainCircuit,
  TrendingUp,
  Users,
  Package,
  Lightbulb,
  RefreshCw,
  AlertCircle,
  Database
} from "lucide-react";

import {
  ResponsiveContainer,
  LineChart,
  Line,
  CartesianGrid,
  XAxis,
  YAxis,
  Tooltip,
  Legend,
  PieChart,
  Pie,
  Cell,
  BarChart,
  Bar
} from "recharts";

import {
  checkAIHealth,
  getPreprocessedData,
  getSalesForecast,
  getCustomerChurn,
  getProductDemand,
  getAIRecommendations
} from "../services/aiService";

import "../styles/AIInsights.css";

const currency = (value) =>
  new Intl.NumberFormat("en-IN", {
    style: "currency",
    currency: "INR",
    maximumFractionDigits: 0
  }).format(value ?? 0);

const COLORS = ["#ef4444", "#f59e0b", "#22c55e"];

function MetricCard({ title, value, Icon, color }) {
  return (
    <div className="ai-metric-card">
      <div
        className="ai-metric-icon"
        style={{ color }}
      >
        <Icon size={25} />
      </div>

      <p>{title}</p>
      <h2>{value ?? "—"}</h2>
    </div>
  );
}

function EmptyState({ message }) {
  return (
    <div className="ai-empty">
      <AlertCircle size={24} />
      <p>{message}</p>
    </div>
  );
}

export default function AIInsights() {

  const [months, setMonths] = useState(3);
  const [refresh, setRefresh] = useState(0);

  const [health, setHealth] = useState(null);
  const [preprocessed, setPreprocessed] = useState(null);
  const [forecast, setForecast] = useState(null);
  const [churn, setChurn] = useState(null);
  const [demand, setDemand] = useState(null);
  const [recommendations, setRecommendations] =
    useState(null);

  const [loading, setLoading] = useState(true);
  const [errors, setErrors] = useState([]);

  useEffect(() => {

    let active = true;

    const loadAIData = async () => {

      setLoading(true);
      setErrors([]);

      setHealth(null);
      setPreprocessed(null);
      setForecast(null);
      setChurn(null);
      setDemand(null);
      setRecommendations(null);

      const requests = [
        ["AI Service", checkAIHealth(), setHealth],

        ["Historical Data",
          getPreprocessedData(), setPreprocessed],

        ["Sales Forecast",
          getSalesForecast(months), setForecast],

        ["Customer Churn",
          getCustomerChurn(), setChurn],

        ["Product Demand",
          getProductDemand(months), setDemand],

        ["Recommendations",
          getAIRecommendations(), setRecommendations]
      ];

      const results = await Promise.allSettled(
        requests.map((item) => item[1])
      );

      if (!active) return;

      const failedRequests = [];

      results.forEach((result, index) => {

        if (result.status === "fulfilled") {

          requests[index][2](result.value);

        } else {

          const error = result.reason;

          failedRequests.push(
            requests[index][0] + ": " +
            (
              error?.response?.data?.message ||
              error?.message ||
              "Unable to load data"
            )
          );
        }
      });

      setErrors(failedRequests);
      setLoading(false);
    };

    loadAIData();

    return () => {
      active = false;
    };

  }, [months, refresh]);

  // Prepare revenue chart data

  const historicalData =
    forecast?.historicalSales || [];

  const revenueData = [
    ...historicalData.map((item, index) => ({
      month: item.month,
      actual: item.actualRevenue,
      predicted:
        index === historicalData.length - 1
          ? item.actualRevenue
          : null
    })),

    ...(forecast?.forecast || []).map((item) => ({
      month: item.month,
      actual: null,
      predicted: item.predictedRevenue
    }))
  ];

  // Prepare churn chart data

  const churnData = churn ? [
    {
      name: "High Risk",
      value: churn.highRiskCustomers
    },
    {
      name: "Medium Risk",
      value: churn.mediumRiskCustomers
    },
    {
      name: "Low Risk",
      value: churn.lowRiskCustomers
    }
  ] : [];

  // Prepare demand chart data

  const demandData =
    (demand?.products || []).slice(0, 10).map(
      (product) => ({
        name: product.productName,
        quantity: product.totalPredictedDemand
      })
    );

  const warnings = [...new Set([
    ...(forecast?.warnings || []),
    ...(churn?.warnings || []),
    ...(demand?.warnings || []),
    ...(recommendations?.warnings || [])
  ])];

  return (
    <div className="ai-page">

      {/* Page header */}

      <div className="ai-header">

        <div>
          <h1>
            <BrainCircuit size={30} />
            AI Business Insights
          </h1>

          <p>
            Predict, analyze and improve your business
            using historical sales data.
          </p>
        </div>

        <div className="ai-controls">

          <select
            value={months}
            disabled={loading}
            onChange={(e) =>
              setMonths(Number(e.target.value))
            }
          >
            <option value={3}>Next 3 Months</option>
            <option value={6}>Next 6 Months</option>
            <option value={12}>Next 12 Months</option>
          </select>

          <button
            disabled={loading}
            onClick={() => setRefresh((v) => v + 1)}
          >
            <RefreshCw
              size={17}
              className={loading ? "ai-spin" : ""}
            />

            {loading ? "Analyzing..." : "Refresh"}
          </button>

        </div>

      </div>

      {/* Service status */}

      <div className="ai-status">

        <span
          className={
            health?.status === "UP"
              ? "ai-online"
              : "ai-offline"
          }
        />

        {loading
          ? "Analyzing business data..."
          : health?.status === "UP"
            ? "AI Service Connected"
            : "AI Service Unavailable"}

      </div>

      {/* Error messages */}

      {errors.length > 0 && (
        <div className="ai-error">
          <strong>Some insights are unavailable</strong>

          {errors.map((error, index) => (
            <p key={index}>{error}</p>
          ))}
        </div>
      )}

      {/* Summary cards */}

      <div className="ai-metrics">

        <MetricCard
          title={`Predicted Revenue (${months} months)`}
          value={
            forecast
              ? currency(forecast.totalPredictedRevenue)
              : null
          }
          Icon={TrendingUp}
          color="#2563eb"
        />

        <MetricCard
          title="High Risk Customers"
          value={churn?.highRiskCustomers}
          Icon={Users}
          color="#ef4444"
        />

        <MetricCard
          title={`Predicted Units (${months} months)`}
          value={demand?.totalPredictedUnits}
          Icon={Package}
          color="#9333ea"
        />

        <MetricCard
          title="Business Recommendations"
          value={recommendations?.totalRecommendations}
          Icon={Lightbulb}
          color="#f59e0b"
        />

      </div>

      {/* Historical data summary */}

      {preprocessed && (
        <div className="ai-panel">

          <h2>
            <Database size={20} />
            Historical Data Summary
          </h2>

          <div className="ai-data-summary">

            <div>
              <span>Original Records</span>
              <strong>{preprocessed.originalRecords}</strong>
            </div>

            <div>
              <span>Valid Records</span>
              <strong>{preprocessed.validRecords}</strong>
            </div>

            <div>
              <span>Removed Records</span>
              <strong>{preprocessed.removedRecords}</strong>
            </div>

            <div>
              <span>Historical Revenue</span>
              <strong>
                {currency(preprocessed.totalRevenue)}
              </strong>
            </div>

          </div>
        </div>
      )}

      {/* Sales forecasting chart */}

      <div className="ai-panel">

        <h2>
          <TrendingUp size={21} />
          AI Revenue Forecast
        </h2>

        {forecast ? (
          <>
            <p className="ai-muted">
              Model: {forecast.model}
              {" | "}
              Historical months: {forecast.historicalMonths}
            </p>

            <ResponsiveContainer width="100%" height={330}>
              <LineChart data={revenueData}>

                <CartesianGrid strokeDasharray="3 3" />

                <XAxis dataKey="month" />

                <YAxis
                  tickFormatter={(v) =>
                    `₹${(v / 1000).toFixed(0)}k`
                  }
                />

                <Tooltip
                  formatter={(value) => currency(value)}
                />

                <Legend />

                <Line
                  type="monotone"
                  dataKey="actual"
                  name="Historical Revenue"
                  stroke="#2563eb"
                  strokeWidth={3}
                  dot={false}
                />

                <Line
                  type="monotone"
                  dataKey="predicted"
                  name="Predicted Revenue"
                  stroke="#9333ea"
                  strokeWidth={3}
                  strokeDasharray="6 4"
                />

              </LineChart>
            </ResponsiveContainer>

            <div className="ai-data-summary">

              <div>
                <span>Regression MAE</span>
                <strong>
                  {currency(
                    forecast.evaluation?.linearRegressionMAE
                  )}
                </strong>
              </div>

              <div>
                <span>Regression RMSE</span>
                <strong>
                  {currency(
                    forecast.evaluation?.linearRegressionRMSE
                  )}
                </strong>
              </div>

              <div>
                <span>Baseline MAE</span>
                <strong>
                  {currency(
                    forecast.evaluation?.baselineMAE
                  )}
                </strong>
              </div>

            </div>

          </>
        ) : (
          <EmptyState
            message="Revenue forecast unavailable. Check your historical sales data."
          />
        )}

      </div>

      {/* Customer churn and product demand charts */}

      <div className="ai-chart-grid">

        <div className="ai-panel">

          <h2>
            <Users size={21} />
            Customer Churn Risk
          </h2>

          {churn && churn.totalCustomers > 0 ? (
            <>
              <ResponsiveContainer width="100%" height={280}>

                <PieChart>

                  <Pie
                    data={churnData}
                    dataKey="value"
                    nameKey="name"
                    innerRadius={60}
                    outerRadius={95}
                    paddingAngle={3}
                  >
                    {churnData.map((item, index) => (
                      <Cell
                        key={item.name}
                        fill={COLORS[index]}
                      />
                    ))}
                  </Pie>

                  <Tooltip />
                  <Legend />

                </PieChart>

              </ResponsiveContainer>

              <p className="ai-muted">
                High-risk customer rate:
                {" "}
                {churn.highRiskCustomerRate}%
              </p>

              <p className="ai-muted">
                Rule-based risk scores, not churn probabilities.
              </p>
            </>
          ) : (
            <EmptyState message="No customer risk data available." />
          )}

        </div>

        <div className="ai-panel">

          <h2>
            <Package size={21} />
            Product Demand Forecast
          </h2>

          {demandData.length > 0 ? (
            <ResponsiveContainer width="100%" height={280}>

              <BarChart data={demandData}>

                <CartesianGrid strokeDasharray="3 3" />

                <XAxis dataKey="name" />

                <YAxis allowDecimals={false} />

                <Tooltip />

                <Bar
                  dataKey="quantity"
                  name="Predicted Units"
                  fill="#9333ea"
                  radius={[6, 6, 0, 0]}
                />

              </BarChart>

            </ResponsiveContainer>
          ) : (
            <EmptyState
              message="Insufficient product sales history."
            />
          )}

          {demand && (
            <p className="ai-muted">
              Products forecast: {demand.predictedProducts}
              {" | "}
              Skipped: {demand.skippedProductsCount}
            </p>
          )}

        </div>

      </div>

      {/* Customer risk table */}

      <div className="ai-panel">

        <h2>
          <Users size={21} />
          Customer Risk Analysis
        </h2>

        {churn?.customers?.length > 0 ? (

          <div className="ai-table-wrapper">

            <table className="ai-table">

              <thead>
                <tr>
                  <th>Customer ID</th>
                  <th>Last Purchase</th>
                  <th>Purchases</th>
                  <th>Purchase Value</th>
                  <th>Risk Score</th>
                  <th>Risk Level</th>
                  <th>Suggested Action</th>
                </tr>
              </thead>

              <tbody>

                {churn.customers.map((customer) => (

                  <tr key={customer.customerId}>

                    <td>#{customer.customerId}</td>

                    <td>{customer.recencyDays} days ago</td>

                    <td>{customer.totalPurchases}</td>

                    <td>
                      {currency(customer.totalPurchaseValue)}
                    </td>

                    <td>{customer.riskScore}/100</td>

                    <td>
                      <span
                        className={
                          "ai-risk " +
                          customer.riskLevel.toLowerCase()
                        }
                      >
                        {customer.riskLevel}
                      </span>
                    </td>

                    <td>{customer.recommendation}</td>

                  </tr>
                ))}

              </tbody>

            </table>

          </div>

        ) : (
          <EmptyState message="No customer records to analyze." />
        )}

      </div>

      {/* Product demand table */}

      <div className="ai-panel">

        <h2>
          <Package size={21} />
          Product Demand Analysis
        </h2>

        {demand?.products?.length > 0 ? (

          <div className="ai-table-wrapper">

            <table className="ai-table">

              <thead>
                <tr>
                  <th>Product</th>
                  <th>First Forecast Month</th>
                  <th>Total Predicted Units</th>
                  <th>Growth</th>
                  <th>Trend</th>
                  <th>Recommendation</th>
                </tr>
              </thead>

              <tbody>

                {demand.products.map((product) => (

                  <tr key={product.productName}>

                    <td>{product.productName}</td>

                    <td>{product.nextMonthDemand}</td>

                    <td>{product.totalPredictedDemand}</td>

                    <td>
                      {product.demandGrowth == null
                        ? "N/A"
                        : `${product.demandGrowth}%`}
                    </td>

                    <td>
                      <span
                        className={
                          "ai-trend " +
                          product.demandTrend.toLowerCase()
                        }
                      >
                        {product.demandTrend}
                      </span>
                    </td>

                    <td>{product.recommendation}</td>

                  </tr>

                ))}

              </tbody>

            </table>

          </div>

        ) : (
          <EmptyState message="No product forecasts available." />
        )}

        {demand?.skippedProducts?.length > 0 && (
          <div className="ai-skipped">
            <h3>Products requiring more data</h3>

            {demand.skippedProducts.map((product) => (
              <p key={product.productName}>
                {product.productName}: {product.reason}
              </p>
            ))}
          </div>
        )}

      </div>

      {/* Business recommendations */}

      <div className="ai-panel">

        <h2>
          <Lightbulb size={22} />
          Intelligent Business Recommendations
        </h2>

        <p className="ai-muted">
          Recommendations use the default three-month
          forecast and customer risk rules.
        </p>

        {recommendations?.recommendations?.length > 0 ? (

          <div className="ai-recommendations">

            {recommendations.recommendations.map((item) => (

              <div
                key={item.id}
                className={
                  "ai-recommendation " +
                  item.priority.toLowerCase()
                }
              >

                <div className="ai-recommendation-header">

                  <span
                    className={
                      "ai-risk " +
                      item.priority.toLowerCase()
                    }
                  >
                    {item.priority} Priority
                  </span>

                  <span className="ai-category">
                    {item.category}
                  </span>

                </div>

                <h3>{item.title}</h3>

                <p>{item.description}</p>

                <div className="ai-action">
                  <Lightbulb size={17} />
                  {item.action}
                </div>

              </div>

            ))}

          </div>

        ) : (
          <EmptyState message="No recommendations available." />
        )}

      </div>

      {/* Model limitations */}

      {warnings.length > 0 && (
        <div className="ai-panel ai-warning">

          <h2>
            <AlertCircle size={21} />
            Prediction Limitations
          </h2>

          <ul>
            {warnings.map((warning) => (
              <li key={warning}>{warning}</li>
            ))}
          </ul>

        </div>
      )}

    </div>
  );
}