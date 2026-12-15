import { useEffect, useState } from "react";
import {
  Users, UserCheck, UserPlus, UserMinus,
  Search, Plus, Pencil, Trash2, X
} from "lucide-react";

import {
  getCustomers,
  createCustomer,
  updateCustomer,
  deleteCustomer,
  getCustomerStats
} from "../services/customerService";

import "../styles/Customers.css";

const emptyForm = {
  fullName: "",
  email: "",
  phone: "",
  company: "",
  address: "",
  status: "New",
  notes: ""
};

export default function Customers() {

  const [customers, setCustomers] = useState([]);
  const [stats, setStats] = useState({});
  const [form, setForm] = useState(emptyForm);
  const [showForm, setShowForm] = useState(false);
  const [editId, setEditId] = useState(null);
  const [search, setSearch] = useState("");
  const [filter, setFilter] = useState("All");
  const [error, setError] = useState("");
  const [message, setMessage] = useState("");
  const [loading, setLoading] = useState(true);
  const [saving, setSaving] = useState(false);

  const loadCustomers = async () => {
    try {
      const [data, statistics] = await Promise.all([
        getCustomers(),
        getCustomerStats()
      ]);

      setCustomers(data);
      setStats(statistics);
    } catch (err) {
      setError("Unable to load customers.");
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    loadCustomers();
  }, []);

  const handleChange = (e) => {
    setForm({
      ...form,
      [e.target.name]: e.target.value
    });
  };

  const openAddForm = () => {
    setForm({ ...emptyForm });
    setEditId(null);
    setError("");
    setMessage("");
    setShowForm(true);
  };

  const openEditForm = (customer) => {
    setForm({
      fullName: customer.fullName || "",
      email: customer.email || "",
      phone: customer.phone || "",
      company: customer.company || "",
      address: customer.address || "",
      status: customer.status || "New",
      notes: customer.notes || ""
    });

    setEditId(customer.id);
    setError("");
    setMessage("");
    setShowForm(true);
  };

  const handleSubmit = async (e) => {
    e.preventDefault();
    setError("");
    setMessage("");
    setSaving(true);

    try {
      if (editId !== null) {
        await updateCustomer(editId, form);
        setMessage("Customer updated successfully.");
      } else {
        await createCustomer(form);
        setMessage("Customer added successfully.");
      }

      setShowForm(false);
      setForm({ ...emptyForm });
      setEditId(null);

      await loadCustomers();

    } catch (err) {
      setError(
        err.response?.data?.message ||
        "Unable to save customer."
      );
    } finally {
      setSaving(false);
    }
  };

  const handleDelete = async (customer) => {
    if (!window.confirm(
      `Delete ${customer.fullName}?`
    )) return;

    setError("");
    setMessage("");

    try {
      await deleteCustomer(customer.id);
      setMessage("Customer deleted successfully.");
      await loadCustomers();
    } catch (err) {
      setError("Unable to delete customer.");
    }
  };

  const filteredCustomers = customers.filter((customer) => {

    const keyword = search.toLowerCase();

    const matchesSearch = [
      customer.fullName,
      customer.email,
      customer.phone,
      customer.company
    ].some(value =>
      (value || "").toLowerCase().includes(keyword)
    );

    const matchesStatus =
      filter === "All" || customer.status === filter;

    return matchesSearch && matchesStatus;
  });

  const cards = [
    {
      title: "Total Customers",
      value: stats.totalCustomers,
      icon: Users,
      color: "blue"
    },
    {
      title: "Active Customers",
      value: stats.activeCustomers,
      icon: UserCheck,
      color: "green"
    },
    {
      title: "New Customers",
      value: stats.newCustomers,
      icon: UserPlus,
      color: "purple"
    },
    {
      title: "Inactive Customers",
      value: stats.inactiveCustomers,
      icon: UserMinus,
      color: "orange"
    }
  ];

  return (
    <div className="customer-page">

      <div className="customer-heading">
        <div>
          <h1>Customer Management</h1>
          <p>Manage and grow your customer relationships.</p>
        </div>

        <button
          className="customer-primary-btn"
          onClick={openAddForm}
        >
          <Plus size={18} />
          Add Customer
        </button>
      </div>

      {error && (
        <div className="customer-error">{error}</div>
      )}

      {message && (
        <div className="customer-success">{message}</div>
      )}

      <div className="customer-stats">

        {cards.map(({ title, value, icon: Icon, color }) => (
          <div className="customer-stat-card" key={title}>
            <div className={`customer-icon ${color}`}>
              <Icon size={23} />
            </div>

            <p>{title}</p>
            <h2>{value ?? "—"}</h2>
          </div>
        ))}

      </div>

      <div className="customer-table-card">

        <div className="customer-toolbar">

          <div className="customer-search">
            <Search size={18} />

            <input
              placeholder="Search customers..."
              value={search}
              onChange={e => setSearch(e.target.value)}
            />
          </div>

          <select
            value={filter}
            onChange={e => setFilter(e.target.value)}
          >
            <option value="All">All Status</option>
            <option value="New">New</option>
            <option value="Active">Active</option>
            <option value="Inactive">Inactive</option>
          </select>

        </div>

        <div className="customer-table-scroll">
          <table className="customer-table">

            <thead>
              <tr>
                <th>Customer Name</th>
                <th>Email</th>
                <th>Phone</th>
                <th>Company</th>
                <th>Status</th>
                <th>Actions</th>
              </tr>
            </thead>

            <tbody>

              {loading ? (
                <tr>
                  <td colSpan="6">Loading customers...</td>
                </tr>
              ) : filteredCustomers.length === 0 ? (
                <tr>
                  <td colSpan="6">No customers found.</td>
                </tr>
              ) : (
                filteredCustomers.map(customer => (
                  <tr key={customer.id}>

                    <td>{customer.fullName}</td>
                    <td>{customer.email || "—"}</td>
                    <td>{customer.phone || "—"}</td>
                    <td>{customer.company || "—"}</td>

                    <td>
                      <span className={
                        `customer-status ${customer.status.toLowerCase()}`
                      }>
                        {customer.status}
                      </span>
                    </td>

                    <td>
                      <div className="customer-actions">

                        <button
                          className="customer-edit"
                          title="Edit customer"
                          aria-label="Edit customer"
                          onClick={() => openEditForm(customer)}
                        >
                          <Pencil size={17} />
                        </button>

                        <button
                          className="customer-delete"
                          title="Delete customer"
                          aria-label="Delete customer"
                          onClick={() => handleDelete(customer)}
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

      {showForm && (
        <div className="customer-modal-overlay">

          <div className="customer-modal">

            <div className="customer-modal-header">
              <h2>
                {editId !== null
                  ? "Edit Customer"
                  : "Add New Customer"}
              </h2>

              <button
                aria-label="Close form"
                disabled={saving}
                onClick={() => setShowForm(false)}
              >
                <X size={22} />
              </button>
            </div>

            {error && (
              <div className="customer-error">{error}</div>
            )}

            <form onSubmit={handleSubmit}>

              <div className="customer-form-grid">

                <label>
                  Full Name *
                  <input
                    name="fullName"
                    value={form.fullName}
                    onChange={handleChange}
                    maxLength={100}
                    required
                  />
                </label>

                <label>
                  Email
                  <input
                    type="email"
                    name="email"
                    value={form.email}
                    onChange={handleChange}
                    maxLength={254}
                  />
                </label>

                <label>
                  Phone Number
                  <input
                    type="tel"
                    name="phone"
                    value={form.phone}
                    onChange={handleChange}
                    maxLength={25}
                  />
                </label>

                <label>
                  Company
                  <input
                    name="company"
                    value={form.company}
                    onChange={handleChange}
                    maxLength={255}
                  />
                </label>

                <label>
                  Status
                  <select
                    name="status"
                    value={form.status}
                    onChange={handleChange}
                  >
                    <option>New</option>
                    <option>Active</option>
                    <option>Inactive</option>
                  </select>
                </label>

                <label>
                  Address
                  <input
                    name="address"
                    value={form.address}
                    onChange={handleChange}
                    maxLength={500}
                  />
                </label>

              </div>

              <label className="customer-notes">
                Notes
                <textarea
                  name="notes"
                  value={form.notes}
                  onChange={handleChange}
                  maxLength={2000}
                  rows={4}
                />
              </label>

              <div className="customer-form-actions">

                <button
                  type="button"
                  className="customer-cancel"
                  disabled={saving}
                  onClick={() => setShowForm(false)}
                >
                  Cancel
                </button>

                <button
                  type="submit"
                  className="customer-primary-btn"
                  disabled={saving}
                >
                  {saving ? "Saving..." : "Save Customer"}
                </button>

              </div>

            </form>

          </div>

        </div>
      )}

    </div>
  );
}