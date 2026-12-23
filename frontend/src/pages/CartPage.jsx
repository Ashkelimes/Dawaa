import { useEffect, useState } from "react";
import { orderApi, USE_MOCK } from "../api";
import ErrorBox from "../components/ErrorBox";
import TraceLabel from "../components/TraceLabel";
import "./StaffPages.css";

// UC-06 View and edit the cart, UC-07 Check out and pay. Items are added from the Catalog page.
export default function CartPage({ onBack }) {
  const [cart, setCart] = useState({ items: [], total: 0 });
  const [address, setAddress] = useState("");
  const [order, setOrder] = useState(null); // the finished order, shown as a confirmation
  const [trace, setTrace] = useState(null);
  const [error, setError] = useState(null);
  const [loading, setLoading] = useState(true);
  const [busy, setBusy] = useState(false);

  async function load() {
    try {
      const { data } = await orderApi.getCart();
      setCart(data);
    } catch (e) {
      setError(e);
    } finally {
      setLoading(false);
    }
  }

  useEffect(() => {
    load();
  }, []);

  async function handleRemove(drugId) {
    setError(null);
    setTrace(null);
    try {
      const { data } = await orderApi.removeFromCart(drugId);
      setCart(data);
    } catch (e) {
      setError(e);
    }
  }

  async function handleCheckout(event) {
    event.preventDefault();
    setBusy(true);
    setError(null);
    setOrder(null);
    setTrace(null);
    try {
      const result = await orderApi.checkout(address);
      setOrder(result.data);
      setTrace(result.trace);
      setAddress("");
    } catch (e) {
      setError(e); // NO_PRESCRIPTION, LIMIT_REACHED, NO_STOCK, PAYMENT_FAILED ... with the aspect trace
    } finally {
      await load(); // a failed checkout leaves the cart as it was
      setBusy(false);
    }
  }

  return (
    <main className="staff">
      <header>
        <strong>Dawaa</strong>
        {USE_MOCK && <span className="badge">mock data</span>}
        <button className="link" onClick={onBack}>Back to menu</button>
      </header>

      <h2>Your cart</h2>
      {order && (
        <div className="info">
          Order placed: {order.orderRef}. Total {Number(order.totalAmount).toFixed(2)}, payment {order.paymentRef}.
        </div>
      )}
      <ErrorBox error={error} />
      <TraceLabel trace={trace} />
      {loading && <p>Loading...</p>}
      {!loading && cart.items.length === 0 && <p>Your cart is empty. Add medicines from the Catalog.</p>}

      {cart.items.length > 0 && (
        <>
          <table>
            <thead>
              <tr><th>Medicine</th><th>Quantity</th><th>Unit price</th><th>Line total</th><th></th></tr>
            </thead>
            <tbody>
              {cart.items.map((item) => (
                <tr key={item.drugId}>
                  <td>{item.drugName}</td>
                  <td>{item.quantity}</td>
                  <td>{Number(item.unitPrice).toFixed(2)}</td>
                  <td>{Number(item.lineTotal).toFixed(2)}</td>
                  <td><button className="link" onClick={() => handleRemove(item.drugId)}>Remove</button></td>
                </tr>
              ))}
            </tbody>
          </table>
          <p className="total">Total: {Number(cart.total).toFixed(2)}</p>

          <form className="checkout" onSubmit={handleCheckout}>
            <h3>Check out</h3>
            <label>
              Delivery address
              <input value={address} onChange={(e) => setAddress(e.target.value)} required />
            </label>
            {USE_MOCK && <p className="note">Mock mode: an address containing FAIL simulates a payment failure.</p>}
            <div><button type="submit" disabled={busy}>{busy ? "Processing..." : "Place order and pay"}</button></div>
          </form>
        </>
      )}
    </main>
  );
}