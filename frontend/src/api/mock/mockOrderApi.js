// Same functions and return shapes as real/orderApi.js, answered from mockData.js.
// The rules copy Member 3's Order Service so mock mode refuses the same way.
import ApiError from "../ApiError";
import { getToken } from "../real/http";
import { drugs, prescriptions, cart, orders, addAudit } from "./mockData";

const delay = (ms = 300) => new Promise((resolve) => setTimeout(resolve, ms));
const money = (n) => Math.round(n * 100) / 100;
const userId = () => Number((getToken() || "").replace("mock-token-", "")); // mock token = "mock-token-<userId>"
const OK = "RoleAuthorization: passed, Prescription: passed, DispensingLimit: passed";

const myItems = () => cart.filter((i) => i.customerId === userId());

function cartResponse() {
  const items = myItems().map((i) => ({ ...i, lineTotal: money(i.unitPrice * i.quantity) }));
  return { items, total: money(items.reduce((sum, i) => sum + i.lineTotal, 0)) };
}

// Approved, not expired, and it lists this drug (like the Prescription Service's coverage check)
function covered(customerId, drugId) {
  const today = new Date().toISOString().slice(0, 10);
  return prescriptions.some(
    (p) => p.customerId === customerId && p.status === "APPROVED" && p.validUntil >= today && p.coveredDrugIds.includes(drugId)
  );
}

function boughtLast30Days(customerId, drugId) {
  const since = Date.now() - 30 * 86400000;
  let total = 0;
  orders
    .filter((o) => o.customerId === customerId && new Date(o.createdAt).getTime() >= since)
    .forEach((o) => o.items.filter((i) => i.drugId === drugId).forEach((i) => (total += i.quantity)));
  return total;
}

// The two regulation checks (aspects) that run when adding to the cart and again at checkout.
function checkRegulations(customerId, drug, requested) {
  if (drug.classification !== "OTC" && !covered(customerId, drug.id)) {
    throw new ApiError(403, "NO_PRESCRIPTION", drug.name + " needs a valid, approved prescription that covers it.",
      "RoleAuthorization: passed, Prescription: blocked");
  }
  if (drug.classification === "CONTROLLED") {
    const bought = boughtLast30Days(customerId, drug.id);
    if (bought + requested > drug.maxQtyPer30Days) {
      throw new ApiError(409, "LIMIT_REACHED",
        "You can buy at most " + drug.maxQtyPer30Days + " of " + drug.name + " in 30 days. Already bought: " + bought + ", requested: " + requested + ".",
        "RoleAuthorization: passed, Prescription: passed, DispensingLimit: blocked");
    }
  }
}

export async function getCart() {
  await delay();
  return { data: cartResponse(), trace: "RoleAuthorization: passed" };
}

export async function addToCart(drugId, qty) {
  await delay();
  if (!drugId || !(qty >= 1)) {
    throw new ApiError(422, "INVALID_INPUT", "A drug and a quantity of at least 1 are required.");
  }
  const drug = drugs.find((d) => d.id === drugId);
  if (!drug) throw new ApiError(404, "NOT_FOUND", "Drug " + drugId + " not found");
  checkRegulations(userId(), drug, qty);
  const item = myItems().find((i) => i.drugId === drugId);
  const newQuantity = (item ? item.quantity : 0) + qty;
  if (drug.stock < newQuantity) {
    throw new ApiError(409, "NO_STOCK", "Not enough stock for " + drug.name + ": available " + drug.stock, OK);
  }
  if (item) item.quantity = newQuantity;
  else cart.push({ id: Date.now(), customerId: userId(), drugId, drugName: drug.name, quantity: qty, unitPrice: drug.price });
  return { data: cartResponse(), trace: OK };
}

export async function removeFromCart(drugId) {
  await delay();
  const index = cart.findIndex((i) => i.customerId === userId() && i.drugId === drugId);
  if (index < 0) throw new ApiError(404, "NOT_IN_CART", "Drug " + drugId + " is not in your cart.");
  cart.splice(index, 1);
  return { data: cartResponse(), trace: "RoleAuthorization: passed" };
}

// Mock-only demo trick: an address containing "FAIL" makes the payment fail (NFR-06).
// The real service retries the payment 3 times, then releases the reserved stock.
export async function checkout(address) {
  await delay(500);
  if (!address || !address.trim()) throw new ApiError(422, "INVALID_INPUT", "A delivery address is required.");
  const items = myItems();
  if (items.length === 0) throw new ApiError(422, "EMPTY_CART", "Your cart is empty.");
  for (const item of items) {
    const drug = drugs.find((d) => d.id === item.drugId);
    checkRegulations(userId(), drug, item.quantity);
    if (drug.stock < item.quantity) {
      throw new ApiError(409, "NO_STOCK", "Not enough stock for " + drug.name + ": available " + drug.stock, OK);
    }
  }
  if (address.toUpperCase().includes("FAIL")) {
    throw new ApiError(402, "PAYMENT_FAILED", "The payment was declined, nothing was charged.",
      OK + ", PaymentRetry: failed after 3 attempts, StockCompensation: released");
  }
  const order = {
    id: orders.length + 1,
    orderRef: "ORD-" + Date.now(),
    customerId: userId(),
    deliveryAddress: address,
    totalAmount: cartResponse().total,
    paymentRef: "TX-" + Date.now(),
    createdAt: new Date().toISOString().slice(0, 19),
    items: items.map((i, n) => ({ id: n + 1, drugId: i.drugId, drugName: i.drugName, quantity: i.quantity, unitPrice: i.unitPrice })),
  };
  order.items.forEach((i) => (drugs.find((d) => d.id === i.drugId).stock -= i.quantity)); // stock is reserved
  orders.push(order);
  items.forEach((i) => cart.splice(cart.indexOf(i), 1)); // empty the cart
  addAudit(userId(), "CUSTOMER", "DISPENSE", "Order " + order.orderRef, "Order Service");
  return { data: order, trace: OK + ", PaymentRetry: passed, ComplianceAudit: recorded" };
}

export async function myOrders() {
  await delay();
  const mine = orders.filter((o) => o.customerId === userId()).sort((a, b) => b.createdAt.localeCompare(a.createdAt));
  return { data: mine.map((o) => ({ ...o })), trace: "RoleAuthorization: passed" };
}