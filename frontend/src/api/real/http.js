// Real HTTP helper: every real api file calls request().
import ApiError from "../ApiError";

const BASE = "/api"; // proxied to the Gateway by vite.config.js
let token = null;

export function setToken(newToken) {
  token = newToken;
}

export function getToken() {
  return token;
}

// App registers a function here. It runs when a logged-in request gets 401 (the token expired
// after 60 minutes, or is invalid), so the app can send the user back to the login page.
let onUnauthorized = null;
export function setUnauthorizedHandler(handler) {
  onUnauthorized = handler;
}

// Returns { data, trace }. data = parsed JSON body, trace = X-Aspect-Trace header.
// Throws ApiError for 4xx/5xx and when the server cannot be reached.
export async function request(method, path, body, asBlob = false) {
  const headers = {};
  // A FormData body (file upload) is sent as is: the browser sets the multipart Content-Type itself.
  const isForm = body instanceof FormData;
  if (body !== undefined && !isForm) headers["Content-Type"] = "application/json";
  if (token) headers["Authorization"] = "Bearer " + token;

  let response;
  try {
    response = await fetch(BASE + path, {
      method,
      headers,
      body: body === undefined ? undefined : isForm ? body : JSON.stringify(body),
    });
  } catch (e) {
    throw new ApiError(0, "NETWORK", "Cannot reach the server");
  }

  const trace = response.headers.get("X-Aspect-Trace"); // null until the aspects set it
  if (response.status === 401 && token && onUnauthorized) onUnauthorized(); // a wrong password at login has no token yet, so it is not caught here
  if (response.ok && asBlob) return { data: await response.blob(), trace }; // file download (prescription image)
  const text = await response.text();
  let data = null;
  try {
    data = text ? JSON.parse(text) : null;
  } catch (e) {
    data = null; // empty or non-JSON body (e.g. a plain 401 from the Gateway)
  }

  if (!response.ok) {
    throw new ApiError(
      response.status,
      data?.reason || "ERROR",
      data?.message || "Request failed (" + response.status + ")",
      trace
    );
  }
  return { data, trace };
}