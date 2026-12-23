import { useEffect, useState } from "react";
import { orderApi, USE_MOCK } from "../api";
import ErrorBox from "../components/ErrorBox";
import "./StaffPages.css";

// UC-08 View order history, newest first.
export default function OrdersPage({ onBack }) {
  const [orders, setOrders] = useState([]);
  const [error, setError] = useState(null);
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    async function load() {
      try {
        const { data } = await orderApi.myOrders();
        setOrders(data);
      } catch (e) {
        setError(e);
      } finally {
        setLoading(false);
      }
    }
    load();
  }, []);

  return (
    <main className="staff">
      <header>
        <strong>Dawaa</strong>
        {USE_MOCK && <span className="badge">mock data</span>}
        <button className="link" onClick={onBack}>Back to menu</button>
      </header>

      <h2>My orders</h2>
      <ErrorBox error={error} />
      {loading && <p>Loading...</p>}
      {!loading && !error && orders.length === 0 && <p>You have not placed any order yet.</p>}
      {orders.map((o) => (
        <div className="order-card" key={o.orderRef}>
          <h3>{o.orderRef}</h3>
          <p className="note">
            {o.createdAt.replace("T", " ").slice(0, 16)}, delivered to {o.deliveryAddress}, payment {o.paymentRef}
          </p>
          <ul>
            {o.items.map((i, n) => (
              <li key={n}>{i.drugName} x {i.quantity} at {Number(i.unitPrice).toFixed(2)}</li>
            ))}
          </ul>
          <strong>Total: {Number(o.totalAmount).toFixed(2)}</strong>
        </div>
      ))}
    </main>
  );
}