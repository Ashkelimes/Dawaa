// Real calls to the Order Service (through the Gateway). Customer role required.
import { request } from "./http";

// A cart answer: { items: [ { id, drugId, drugName, quantity, unitPrice, lineTotal } ], total }

// GET /cart -> { data: cart, trace }
export function getCart() {
  return request("GET", "/cart");
}

// POST /cart/items { drugId, qty } -> { data: cart, trace }
// Refusals: 403 NO_PRESCRIPTION, 409 LIMIT_REACHED, 409 NO_STOCK, 422 INVALID_INPUT
export function addToCart(drugId, qty) {
  return request("POST", "/cart/items", { drugId, qty });
}

// DELETE /cart/items/{drugId} -> { data: cart, trace }. Refusal: 404 NOT_IN_CART
export function removeFromCart(drugId) {
  return request("DELETE", "/cart/items/" + drugId);
}

// POST /checkout { address } -> 201 { data: order, trace }
// order = { id, orderRef, deliveryAddress, totalAmount, paymentRef, createdAt, items: [ { drugId, drugName, quantity, unitPrice } ] }
// Refusals: 422 EMPTY_CART / INVALID_INPUT, 403 NO_PRESCRIPTION, 409 LIMIT_REACHED / NO_STOCK, 402 PAYMENT_FAILED
export function checkout(address) {
  return request("POST", "/checkout", { address });
}

// GET /orders/mine -> { data: [order], trace }, newest first
export function myOrders() {
  return request("GET", "/orders/mine");
}