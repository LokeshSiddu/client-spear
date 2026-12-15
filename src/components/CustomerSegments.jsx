import {
  Crown,
  Heart,
  Repeat,
  User,
  AlertTriangle,
} from "lucide-react";

const segments = [
  {
    name: "VIP",
    icon: Crown,
    color: "#9333ea",
    background: "#f3e8ff",
    description: "High-value customers",
  },
  {
    name: "Loyal",
    icon: Heart,
    color: "#16a34a",
    background: "#dcfce7",
    description: "Frequent customers",
  },
  {
    name: "Repeat",
    icon: Repeat,
    color: "#2563eb",
    background: "#dbeafe",
    description: "Returning customers",
  },
  {
    name: "One-Time",
    icon: User,
    color: "#0891b2",
    background: "#cffafe",
    description: "Single-purchase customers",
  },
  {
    name: "At Risk",
    icon: AlertTriangle,
    color: "#dc2626",
    background: "#fee2e2",
    description: "Customers needing follow-up",
  },
];

export default function CustomerSegments({
  customers = [],
}) {
  return (
    <section className="segment-section">

      <h3>Customer Segmentation</h3>

      <p className="segment-subtitle">
        Purchasing behaviour of the top recorded customers
      </p>

      <div className="segment-grid">

        {segments.map((segment) => {

          const Icon = segment.icon;

          const count = customers.filter(
            (customer) =>
              customer.segment === segment.name
          ).length;

          return (
            <div
              className="segment-card"
              key={segment.name}
            >

              <div
                className="segment-icon"
                style={{
                  color: segment.color,
                  background: segment.background,
                }}
              >
                <Icon size={24} />
              </div>

              <h4>{segment.name}</h4>

              <h2 style={{ color: segment.color }}>
                {count}
              </h2>

              <p>{segment.description}</p>

            </div>
          );
        })}

      </div>

      <small className="segment-note">
        Based on the {customers.length} customers
        included in the top customer rankings,
        not the entire customer database.
      </small>

    </section>
  );
}
