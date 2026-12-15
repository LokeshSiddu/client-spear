import { useEffect, useState } from "react";

import {
  IndianRupee,
  ShoppingCart,
  Wallet,
  Clock,
  Plus,
  Search,
  Pencil,
  Trash2,
  X,
} from "lucide-react";

import {
  getSales,
  createSale,
  updateSale,
  deleteSale,
  getSaleStats,
} from "../services/saleService";

import { getCustomers } from "../services/customerService";

import "../styles/Sales.css";

const today = () => {
  const date = new Date();

  return new Date(
    date.getTime() - date.getTimezoneOffset() * 60000
  ).toISOString().split("T")[0];
};

const emptyForm = () => ({
  customerId: "",
  productName: "",
  category: "",
  quantity: 1,
  unitPrice: "",
  discount: 0,
  paidAmount: 0,
  paymentMethod: "",
  saleDate: today(),
  notes: "",
});

const money = (value) =>
  Number(value || 0).toLocaleString("en-IN", {
    style: "currency",
    currency: "INR",
    maximumFractionDigits: 2,
  });

const getError = (error, fallback) =>
  error.response?.data?.message || fallback;

export default function Sales() {
  const [sales, setSales] = useState([]);
  const [customers, setCustomers] = useState([]);
  const [stats, setStats] = useState(null);

  const [search, setSearch] = useState("");
  const [statusFilter, setStatusFilter] = useState("All");
  const [yearFilter, setYearFilter] = useState("All");

  const [showModal, setShowModal] = useState(false);
  const [editingId, setEditingId] = useState(null);

  const [form, setForm] = useState(emptyForm);

  const [loading, setLoading] = useState(true);
  const [saving, setSaving] = useState(false);

  const [error, setError] = useState("");
  const [formError, setFormError] = useState("");
  const [success, setSuccess] = useState("");

  const loadData = async () => {
    setLoading(true);

    try {
      const [salesData, customerData, statsData] =
        await Promise.all([
          getSales(),
          getCustomers(),
          getSaleStats(),
        ]);

      setSales(salesData);
      setCustomers(customerData);
      setStats(statsData);
      setError("");
    } catch (err) {
      setError(getError(err, "Unable to load sales"));
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    loadData();
  }, []);

  const customerName = (id) =>
    customers.find((c) => c.id === id)?.fullName ||
    "Deleted Customer";

  const subtotal =
    Math.round(
      Number(form.quantity || 0) *
      Number(form.unitPrice || 0) * 100
    ) / 100;

  const totalAmount =
    Math.round(
      (subtotal - Number(form.discount || 0)) * 100
    ) / 100;

  const pendingAmount =
    Math.round(
      (totalAmount - Number(form.paidAmount || 0)) * 100
    ) / 100;

  const paymentStatus =
    pendingAmount === 0
      ? "Paid"
      : Number(form.paidAmount) === 0
      ? "Pending"
      : "Partial";

  const invalidAmounts =
    totalAmount < 0 || pendingAmount < 0;

  const years = [
    ...new Set(
      sales.map((sale) => sale.saleDate.slice(0, 4))
    ),
  ].sort().reverse();

  const filteredSales = sales.filter((sale) => {
    const keyword = search.toLowerCase();

    const matchesSearch = [
      sale.productName,
      sale.category,
      sale.paymentMethod,
      customerName(sale.customerId),
    ].some((value) =>
      String(value || "").toLowerCase().includes(keyword)
    );

    const matchesStatus =
      statusFilter === "All" ||
      sale.paymentStatus === statusFilter;

    const matchesYear =
      yearFilter === "All" ||
      sale.saleDate.startsWith(yearFilter);

    return matchesSearch && matchesStatus && matchesYear;
  });

  const handleChange = (event) => {
    const { name, value } = event.target;

    setForm((previous) => ({
      ...previous,
      [name]: value,
    }));
  };

  const openAddModal = () => {
    setEditingId(null);
    setForm(emptyForm());
    setFormError("");
    setSuccess("");
    setShowModal(true);
  };

  const openEditModal = (sale) => {
    setEditingId(sale.id);

    setForm({
      customerId: sale.customerId,
      productName: sale.productName,
      category: sale.category || "",
      quantity: sale.quantity,
      unitPrice: sale.unitPrice,
      discount: sale.discount,
      paidAmount: sale.paidAmount,
      paymentMethod: sale.paymentMethod || "",
      saleDate: sale.saleDate,
      notes: sale.notes || "",
    });

    setFormError("");
    setSuccess("");
    setShowModal(true);
  };

  const handleSubmit = async (event) => {
    event.preventDefault();
    setFormError("");

    if (invalidAmounts) {
      setFormError(
        "Discount or paid amount exceeds the allowed amount."
      );
      return;
    }

    setSaving(true);

    const payload = {
      ...form,
      customerId: Number(form.customerId),
      quantity: Number(form.quantity),
      unitPrice: Number(form.unitPrice),
      discount: Number(form.discount || 0),
      paidAmount: Number(form.paidAmount || 0),
    };

    try {
      if (editingId !== null) {
        await updateSale(editingId, payload);
        setSuccess("Sale updated successfully");
      } else {
        await createSale(payload);
        setSuccess("Sale added successfully");
      }

      setShowModal(false);
      await loadData();
    } catch (err) {
      setFormError(getError(err, "Unable to save sale"));
    } finally {
      setSaving(false);
    }
  };

  const handleDelete = async (id) => {
    if (!window.confirm("Delete this sales record?")) {
      return;
    }

    try {
      setSuccess("");
      setError("");

      await deleteSale(id);

      setSuccess("Sale deleted successfully");
      await loadData();
    } catch (err) {
      setError(getError(err, "Unable to delete sale"));
    }
  };

  const cards = [
    {
      title: "Total Revenue",
      value: money(stats?.totalRevenue),
      icon: IndianRupee,
      color: "blue",
    },
    {
      title: "Total Sales",
      value: stats?.totalSales || 0,
      icon: ShoppingCart,
      color: "purple",
    },
    {
      title: "Received Payments",
      value: money(stats?.totalPaidAmount),
      icon: Wallet,
      color: "green",
    },
    {
      title: "Pending Payments",
      value: money(stats?.totalPendingAmount),
      icon: Clock,
      color: "orange",
    },
  ];

  return (
    <div className="sales-page">
      <div className="sales-heading">
        <div>
          <h1>Sales Management</h1>
          <p>
            Manage transactions, payments and customer
            purchase history.
          </p>
        </div>

        <button
          className="sales-primary-btn"
          onClick={openAddModal}
        >
          <Plus size={19} />
          Add Sale
        </button>
      </div>

      {error && (
        <div className="sales-error">{error}</div>
      )}

      {success && (
        <div className="sales-success">{success}</div>
      )}

      <div className="sales-stats">
        {cards.map((card) => (
          <div
            className="sales-stat-card"
            key={card.title}
          >
            <div className={`sales-icon ${card.color}`}>
              <card.icon size={24} />
            </div>

            <p>{card.title}</p>

            <h2>
              {stats ? card.value : "—"}
            </h2>
          </div>
        ))}
      </div>

      <div className="sales-table-card">
        <div className="sales-toolbar">
          <div className="sales-search">
            <Search size={19} />

            <input
              placeholder="Search sales..."
              value={search}
              onChange={(e) => setSearch(e.target.value)}
            />
          </div>

          <select
            value={statusFilter}
            onChange={(e) =>
              setStatusFilter(e.target.value)
            }
          >
            <option value="All">All Payments</option>
            <option value="Paid">Paid</option>
            <option value="Partial">Partial</option>
            <option value="Pending">Pending</option>
          </select>

          <select
            value={yearFilter}
            onChange={(e) =>
              setYearFilter(e.target.value)
            }
          >
            <option value="All">All Years</option>

            {years.map((year) => (
              <option key={year} value={year}>
                {year}
              </option>
            ))}
          </select>
        </div>

        <div className="sales-table-scroll">
          <table className="sales-table">
            <thead>
              <tr>
                <th>Customer</th>
                <th>Product</th>
                <th>Quantity</th>
                <th>Total Amount</th>
                <th>Paid</th>
                <th>Pending</th>
                <th>Status</th>
                <th>Sale Date</th>
                <th>Actions</th>
              </tr>
            </thead>

            <tbody>
              {loading ? (
                <tr>
                  <td colSpan="9">Loading sales...</td>
                </tr>
              ) : filteredSales.length === 0 ? (
                <tr>
                  <td colSpan="9">
                    No sales records found.
                  </td>
                </tr>
              ) : (
                filteredSales.map((sale) => (
                  <tr key={sale.id}>
                    <td>
                      {customerName(sale.customerId)}
                    </td>

                    <td>
                      <strong>{sale.productName}</strong>
                      <small>{sale.category}</small>
                    </td>

                    <td>{sale.quantity}</td>
                    <td>{money(sale.totalAmount)}</td>
                    <td>{money(sale.paidAmount)}</td>
                    <td>{money(sale.pendingAmount)}</td>

                    <td>
                      <span
                        className={
                          `sales-status ${
                            sale.paymentStatus.toLowerCase()
                          }`
                        }
                      >
                        {sale.paymentStatus}
                      </span>
                    </td>

                    <td>{sale.saleDate}</td>

                    <td>
                      <div className="sales-actions">
                        <button
                          className="sales-edit"
                          title="Edit sale"
                          aria-label="Edit sale"
                          onClick={() =>
                            openEditModal(sale)
                          }
                        >
                          <Pencil size={17} />
                        </button>

                        <button
                          className="sales-delete"
                          title="Delete sale"
                          aria-label="Delete sale"
                          onClick={() =>
                            handleDelete(sale.id)
                          }
                        >
                          <Trash2 size={17} />
                        </button>
                      </div>
                    </td>
                  </tr>
                ))
              )}
            </tbody>
          </table>
        </div>
      </div>

      {showModal && (
        <div className="sales-modal-overlay">
          <div
            className="sales-modal"
            role="dialog"
            aria-modal="true"
            aria-labelledby="sales-modal-title"
          >
            <div className="sales-modal-header">
              <h2 id="sales-modal-title">
                {editingId !== null
                  ? "Edit Sale"
                  : "Add New Sale"}
              </h2>

              <button
                type="button"
                aria-label="Close"
                disabled={saving}
                onClick={() => setShowModal(false)}
              >
                <X size={23} />
              </button>
            </div>

            {formError && (
              <div className="sales-error">
                {formError}
              </div>
            )}

            <form onSubmit={handleSubmit}>
              <div className="sales-form-grid">
                <label>
                  Customer *
                  <select
                    name="customerId"
                    value={form.customerId}
                    onChange={handleChange}
                    required
                  >
                    <option value="">
                      Select Customer
                    </option>

                    {customers.map((customer) => (
                      <option
                        key={customer.id}
                        value={customer.id}
                      >
                        {customer.fullName}
                      </option>
                    ))}
                  </select>
                </label>

                <label>
                  Product Name *
                  <input
                    name="productName"
                    value={form.productName}
                    onChange={handleChange}
                    maxLength={150}
                    required
                  />
                </label>

                <label>
                  Category
                  <input
                    name="category"
                    value={form.category}
                    onChange={handleChange}
                    maxLength={100}
                  />
                </label>

                <label>
                  Quantity *
                  <input
                    type="number"
                    name="quantity"
                    min="1"
                    step="1"
                    value={form.quantity}
                    onChange={handleChange}
                    required
                  />
                </label>

                <label>
                  Unit Price (₹) *
                  <input
                    type="number"
                    name="unitPrice"
                    min="0"
                    step="0.01"
                    value={form.unitPrice}
                    onChange={handleChange}
                    required
                  />
                </label>

                <label>
                  Discount (₹)
                  <input
                    type="number"
                    name="discount"
                    min="0"
                    step="0.01"
                    value={form.discount}
                    onChange={handleChange}
                  />
                </label>

                <label>
                  Paid Amount (₹)
                  <input
                    type="number"
                    name="paidAmount"
                    min="0"
                    step="0.01"
                    value={form.paidAmount}
                    onChange={handleChange}
                  />
                </label>

                <label>
                  Payment Method
                  <select
                    name="paymentMethod"
                    value={form.paymentMethod}
                    onChange={handleChange}
                  >
                    <option value="">Select Method</option>
                    <option>Cash</option>
                    <option>UPI</option>
                    <option>Credit Card</option>
                    <option>Debit Card</option>
                    <option>Bank Transfer</option>
                    <option>Cheque</option>
                    <option>Other</option>
                  </select>
                </label>

                <label>
                  Sale Date *
                  <input
                    type="date"
                    name="saleDate"
                    max={today()}
                    value={form.saleDate}
                    onChange={handleChange}
                    required
                  />
                </label>

                <label className="sales-notes">
                  Notes
                  <textarea
                    name="notes"
                    value={form.notes}
                    onChange={handleChange}
                    rows="3"
                    maxLength={2000}
                  />
                </label>
              </div>

              <div className="sales-calculation">
                <h3>Payment Summary</h3>

                <div>
                  <span>Subtotal</span>
                  <strong>{money(subtotal)}</strong>
                </div>

                <div>
                  <span>Discount</span>
                  <strong>{money(form.discount)}</strong>
                </div>

                <div>
                  <span>Total Amount</span>
                  <strong>{money(totalAmount)}</strong>
                </div>

                <div>
                  <span>Paid Amount</span>
                  <strong>{money(form.paidAmount)}</strong>
                </div>

                <div>
                  <span>Pending Amount</span>
                  <strong>{money(pendingAmount)}</strong>
                </div>

                <div>
                  <span>Payment Status</span>

                  {invalidAmounts ? (
                    <strong>Invalid Amount</strong>
                  ) : (
                    <span
                      className={
                        `sales-status ${
                          paymentStatus.toLowerCase()
                        }`
                      }
                    >
                      {paymentStatus}
                    </span>
                  )}
                </div>
              </div>

              <div className="sales-form-actions">
                <button
                  type="button"
                  className="sales-cancel"
                  disabled={saving}
                  onClick={() => setShowModal(false)}
                >
                  Cancel
                </button>

                <button
                  type="submit"
                  className="sales-primary-btn"
                  disabled={saving || invalidAmounts}
                >
                  {saving
                    ? "Saving..."
                    : editingId !== null
                    ? "Update Sale"
                    : "Save Sale"}
                </button>
              </div>
            </form>
          </div>
        </div>
      )}
    </div>
  );
}