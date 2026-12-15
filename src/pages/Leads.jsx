import { useEffect, useState } from "react";

import {
  Users,
  UserCheck,
  TrendingUp,
  IndianRupee,
  Plus,
  Search,
  Pencil,
  Trash2,
  UserPlus,
  X
} from "lucide-react";

import {
  getLeads,
  createLead,
  updateLead,
  deleteLead,
  getLeadStats,
  convertLead
} from "../services/leadService";

import "../styles/Leads.css";

const emptyForm = {
  fullName: "",
  email: "",
  phone: "",
  company: "",
  source: "",
  status: "New",
  priority: "Medium",
  expectedValue: "",
  notes: ""
};

const statuses = [
  "New",
  "Contacted",
  "Qualified",
  "Negotiation",
  "Converted",
  "Lost"
];

const priorities = ["Low", "Medium", "High"];

const money = (value) =>
  Number(value || 0).toLocaleString("en-IN", {
    style: "currency",
    currency: "INR",
    maximumFractionDigits: 2
  });

export default function Leads() {

  const [leads, setLeads] = useState([]);
  const [stats, setStats] = useState(null);
  const [search, setSearch] = useState("");
  const [statusFilter, setStatusFilter] = useState("All");
  const [priorityFilter, setPriorityFilter] = useState("All");

  const [showModal, setShowModal] = useState(false);
  const [editingId, setEditingId] = useState(null);
  const [form, setForm] = useState(emptyForm);

  const [loading, setLoading] = useState(true);
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState("");
  const [success, setSuccess] = useState("");

  const errorMessage = (err) =>
    err.response?.data?.message ||
    "Operation failed. Please try again.";

  const loadLeads = async () => {
    setLoading(true);

    try {
      const [leadData, statsData] = await Promise.all([
        getLeads(),
        getLeadStats()
      ]);

      setLeads(leadData);
      setStats(statsData);

    } catch (err) {
      setError(errorMessage(err));
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    loadLeads();
  }, []);

  const openAddModal = () => {
    setEditingId(null);
    setForm({ ...emptyForm });
    setError("");
    setSuccess("");
    setShowModal(true);
  };

  const openEditModal = (lead) => {
    setEditingId(lead.id);

    setForm({
      fullName: lead.fullName || "",
      email: lead.email || "",
      phone: lead.phone || "",
      company: lead.company || "",
      source: lead.source || "",
      status: lead.status || "New",
      priority: lead.priority || "Medium",
      expectedValue: lead.expectedValue ?? "",
      notes: lead.notes || ""
    });

    setError("");
    setSuccess("");
    setShowModal(true);
  };

  const handleChange = (event) => {
    const { name, value } = event.target;

    setForm(previous => ({
      ...previous,
      [name]: value
    }));
  };

  const handleSave = async (event) => {
    event.preventDefault();

    if (busy) return;

    setBusy(true);
    setError("");
    setSuccess("");

    const payload = {
      ...form,
      expectedValue:
        form.expectedValue === ""
          ? null
          : Number(form.expectedValue)
    };

    try {
      if (editingId !== null) {
        await updateLead(editingId, payload);
        setSuccess("Lead updated successfully.");
      } else {
        await createLead(payload);
        setSuccess("Lead added successfully.");
      }

      setShowModal(false);
      setForm({ ...emptyForm });

      await loadLeads();

    } catch (err) {
      setError(errorMessage(err));
    } finally {
      setBusy(false);
    }
  };

  const handleDelete = async (lead) => {

    if (busy) return;

    if (!window.confirm(`Delete ${lead.fullName}?`)) {
      return;
    }

    setBusy(true);
    setError("");
    setSuccess("");

    try {
      await deleteLead(lead.id);
      setSuccess("Lead deleted successfully.");
      await loadLeads();

    } catch (err) {
      setError(errorMessage(err));
    } finally {
      setBusy(false);
    }
  };

  const handleConvert = async (lead) => {

    if (busy) return;

    if (!window.confirm(
      `Convert ${lead.fullName} into a customer?`
    )) {
      return;
    }

    setBusy(true);
    setError("");
    setSuccess("");

    try {
      await convertLead(lead.id);

      setSuccess(
        `${lead.fullName} converted into a customer.`
      );

      await loadLeads();

    } catch (err) {
      setError(errorMessage(err));
    } finally {
      setBusy(false);
    }
  };

  const filteredLeads = leads.filter(lead => {

    const keyword = search.trim().toLowerCase();

    const matchesSearch = [
      lead.fullName,
      lead.email,
      lead.phone,
      lead.company,
      lead.source
    ].some(value =>
      String(value || "").toLowerCase().includes(keyword)
    );

    const matchesStatus =
      statusFilter === "All" ||
      lead.status === statusFilter;

    const matchesPriority =
      priorityFilter === "All" ||
      lead.priority === priorityFilter;

    return (
      matchesSearch &&
      matchesStatus &&
      matchesPriority
    );
  });

  const statCards = [
    {
      label: "Total Leads",
      value: stats?.totalLeads ?? "—",
      icon: Users,
      color: "blue"
    },
    {
      label: "Converted Leads",
      value: stats?.convertedLeads ?? "—",
      icon: UserCheck,
      color: "green"
    },
    {
      label: "Conversion Rate",
      value: stats ? `${stats.conversionRate}%` : "—",
      icon: TrendingUp,
      color: "purple"
    },
    {
      label: "Expected Revenue",
      value: stats ? money(stats.expectedRevenue) : "—",
      icon: IndianRupee,
      color: "orange"
    }
  ];

  return (
    <div className="lead-page">

      <div className="lead-heading">
        <div>
          <h1>Lead Management</h1>
          <p>
            Manage potential customers and grow your business.
          </p>
        </div>

        <button
          className="lead-primary-btn"
          onClick={openAddModal}
          disabled={busy}
        >
          <Plus size={19} />
          Add Lead
        </button>
      </div>

      {error && !showModal && (
        <div className="lead-error">{error}</div>
      )}

      {success && (
        <div className="lead-success">{success}</div>
      )}

      <div className="lead-stats">
        {statCards.map(card => {
          const Icon = card.icon;

          return (
            <div className="lead-stat-card" key={card.label}>
              <div className={`lead-icon ${card.color}`}>
                <Icon size={23} />
              </div>

              <p>{card.label}</p>
              <h2>{card.value}</h2>
            </div>
          );
        })}
      </div>

      <div className="lead-table-card">

        <div className="lead-toolbar">

          <div className="lead-search">
            <Search size={19} />

            <input
              placeholder="Search leads..."
              value={search}
              onChange={e => setSearch(e.target.value)}
            />
          </div>

          <select
            value={statusFilter}
            onChange={e => setStatusFilter(e.target.value)}
          >
            <option value="All">All Statuses</option>

            {statuses.map(status => (
              <option key={status}>{status}</option>
            ))}
          </select>

          <select
            value={priorityFilter}
            onChange={e => setPriorityFilter(e.target.value)}
          >
            <option value="All">All Priorities</option>

            {priorities.map(priority => (
              <option key={priority}>{priority}</option>
            ))}
          </select>

        </div>

        <div className="lead-table-scroll">
          <table className="lead-table">

            <thead>
              <tr>
                <th>Lead Name</th>
                <th>Company</th>
                <th>Source</th>
                <th>Priority</th>
                <th>Expected Value</th>
                <th>Status</th>
                <th>Actions</th>
              </tr>
            </thead>

            <tbody>

              {loading ? (
                <tr>
                  <td colSpan="7">Loading leads...</td>
                </tr>
              ) : filteredLeads.length === 0 ? (
                <tr>
                  <td colSpan="7">No leads found.</td>
                </tr>
              ) : filteredLeads.map(lead => (

                <tr key={lead.id}>

                  <td>
                    <strong>{lead.fullName}</strong>
                    <small>{lead.email || "—"}</small>
                  </td>

                  <td>{lead.company || "—"}</td>

                  <td>{lead.source || "—"}</td>

                  <td>
                    <span className={
                      `lead-priority ${lead.priority.toLowerCase()}`
                    }>
                      {lead.priority}
                    </span>
                  </td>

                  <td>
                    {lead.expectedValue == null
                      ? "—"
                      : money(lead.expectedValue)}
                  </td>

                  <td>
                    <span className={
                      `lead-status ${lead.status.toLowerCase()}`
                    }>
                      {lead.status}
                    </span>
                  </td>

                  <td>
                    <div className="lead-actions">

                      {lead.status !== "Converted" && (
                        <button
                          className="lead-edit"
                          title="Edit lead"
                          aria-label="Edit lead"
                          disabled={busy}
                          onClick={() => openEditModal(lead)}
                        >
                          <Pencil size={17} />
                        </button>
                      )}

                      {lead.status !== "Converted" &&
                       lead.status !== "Lost" && (
                        <button
                          className="lead-convert"
                          title="Convert to customer"
                          aria-label="Convert to customer"
                          disabled={busy}
                          onClick={() => handleConvert(lead)}
                        >
                          <UserPlus size={17} />
                        </button>
                      )}

                      {lead.status !== "Converted" && (
                        <button
                          className="lead-delete"
                          title="Delete lead"
                          aria-label="Delete lead"
                          disabled={busy}
                          onClick={() => handleDelete(lead)}
                        >
                          <Trash2 size={17} />
                        </button>
                      )}

                    </div>
                  </td>

                </tr>
              ))}

            </tbody>

          </table>
        </div>
      </div>

      {showModal && (

        <div className="lead-modal-overlay">

          <div
            className="lead-modal"
            role="dialog"
            aria-modal="true"
            aria-labelledby="lead-modal-title"
          >

            <div className="lead-modal-header">

              <h2 id="lead-modal-title">
                {editingId !== null ? "Edit Lead" : "Add New Lead"}
              </h2>

              <button
                type="button"
                aria-label="Close"
                disabled={busy}
                onClick={() => setShowModal(false)}
              >
                <X size={23} />
              </button>

            </div>

            {error && (
              <div className="lead-error">{error}</div>
            )}

            <form onSubmit={handleSave}>

              <div className="lead-form-grid">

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
                  Phone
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
                  Lead Source
                  <select
                    name="source"
                    value={form.source}
                    onChange={handleChange}
                  >
                    <option value="">Select Source</option>

                    {[
                      "Website",
                      "Instagram",
                      "Facebook",
                      "LinkedIn",
                      "Referral",
                      "Phone Call",
                      "Email",
                      "Other"
                    ].map(source => (
                      <option key={source}>{source}</option>
                    ))}

                  </select>
                </label>

                <label>
                  Status
                  <select
                    name="status"
                    value={form.status}
                    onChange={handleChange}
                  >
                    {statuses
                      .filter(s => s !== "Converted")
                      .map(status => (
                        <option key={status}>{status}</option>
                      ))}
                  </select>
                </label>

                <label>
                  Priority
                  <select
                    name="priority"
                    value={form.priority}
                    onChange={handleChange}
                  >
                    {priorities.map(priority => (
                      <option key={priority}>{priority}</option>
                    ))}
                  </select>
                </label>

                <label>
                  Expected Value (₹)
                  <input
                    type="number"
                    name="expectedValue"
                    min="0"
                    max="9999999999999.99"
                    step="0.01"
                    value={form.expectedValue}
                    onChange={handleChange}
                  />
                </label>

                <label className="lead-notes">
                  Notes
                  <textarea
                    name="notes"
                    rows="4"
                    value={form.notes}
                    onChange={handleChange}
                    maxLength={2000}
                  />
                </label>

              </div>

              <div className="lead-form-actions">

                <button
                  type="button"
                  className="lead-cancel"
                  disabled={busy}
                  onClick={() => setShowModal(false)}
                >
                  Cancel
                </button>

                <button
                  type="submit"
                  className="lead-primary-btn"
                  disabled={busy}
                >
                  {busy
                    ? "Saving..."
                    : editingId !== null
                      ? "Update Lead"
                      : "Save Lead"}
                </button>

              </div>

            </form>

          </div>

        </div>

      )}

    </div>
  );
}