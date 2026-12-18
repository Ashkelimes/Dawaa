// Real calls to the User Service (through the Gateway). Contract: contracts/api-contracts.md
import { request } from "./http";

// -> { data: { token, role, userId }, trace }
export function login(email, password) {
  return request("POST", "/auth/login", { email, password });
}

// -> 201, no body
export function register(fullName, email, password) {
  return request("POST", "/auth/register", { fullName, email, password });
}