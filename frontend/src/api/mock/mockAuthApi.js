// Same functions and return shape as real/authApi.js, but answered from mockData.js.
import ApiError from "../ApiError";
import { users } from "./mockData";

const delay = (ms = 300) => new Promise((resolve) => setTimeout(resolve, ms)); // feels like a network call

export async function login(email, password) {
  await delay();
  const user = users.find((u) => u.email === email && u.password === password);
  if (!user) throw new ApiError(401, "INVALID_CREDENTIALS", "Wrong email or password");
  return { data: { token: "mock-token-" + user.userId, role: user.role, userId: user.userId }, trace: null };
}

export async function register(fullName, email, password) {
  await delay();
  if (users.some((u) => u.email === email)) {
    throw new ApiError(409, "EMAIL_ALREADY_EXISTS", "An account with this email already exists.");
  }
  users.push({ userId: users.length + 1, fullName, email, password, role: "CUSTOMER" });
  return { data: null, trace: null };
}