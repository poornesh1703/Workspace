
// All backend API calls are handled here.

let csrfToken = null;

// Get a CSRF security token from Spring Boot.
async function ensureCsrfToken() {
  const response = await fetch("/api/auth/csrf", {
    credentials: "same-origin",
  });

  const data = await response.json().catch(() => null);

  if (!response.ok) {
    throw new Error(
      data?.error || "Could not obtain security token."
    );
  }

  csrfToken = data?.token || null;

  if (!csrfToken) {
    throw new Error("Security token is missing.");
  }
}

// Common function for all backend requests.
async function call(url, options = {}) {
  const method = (options.method || "GET").toUpperCase();

  const headers = {
    ...(options.headers || {}),
  };

  if (options.body && !headers["Content-Type"]) {
    headers["Content-Type"] = "application/json";
  }

  // Obtain a CSRF token before sending a request that changes data.
  if (!["GET", "HEAD", "OPTIONS", "TRACE"].includes(method)) {
    if (!csrfToken) {
      await ensureCsrfToken();
    }

    headers["X-XSRF-TOKEN"] = csrfToken;
  }

  const response = await fetch(url, {
    ...options,
    method,
    headers,
    credentials: "same-origin",
  });

  const data = await response.json().catch(() => null);

  if (!response.ok) {
    throw new Error(data?.error || "Something went wrong.");
  }

  return data;
}

// Access requests
export const listRequests = () => call("/api/requests");

export const createRequest = (employeeName, system, reason) =>
  call("/api/requests", {
    method: "POST",
    body: JSON.stringify({ system, reason }),
  });

export const approveRequest = (id, managerName) =>
  call(`/api/requests/${id}/approve`, {
    method: "POST",
    body: JSON.stringify({ managerName }),
  });

export const rejectRequest = (id, managerName, reason) =>
  call(`/api/requests/${id}/reject`, {
    method: "POST",
    body: JSON.stringify({ managerName, reason }),
  });

// Authentication
export const login = async (fullName, email, password, role) => {
  await ensureCsrfToken();

  return call("/api/auth/login", {
    method: "POST",
    body: JSON.stringify({ fullName, email, password, role }),
  });
};

export const logout = () =>
  call("/api/auth/logout", {
    method: "POST",
  });

export const getCurrentUser = () =>
  call("/api/auth/me");

export const register = (
  fullName,
  email,
  mobileNumber,
  password,
  role,
  employeeId
) =>
  call("/api/auth/register", {
    method: "POST",
    body: JSON.stringify({
      fullName,
      email,
      mobileNumber,
      password,
      role,
      employeeId,
    }),
  });

// Profile
export const updateProfile = (id, role, profile) =>
  call(`/api/auth/profile/${id}?role=${encodeURIComponent(role)}`, {
    method: "PUT",
    body: JSON.stringify(profile),
  });
// HR Employee Management

// Create a new employee or manager.
export const createEmployee = (employee) =>
  call("/api/hr/employees", {
    method: "POST",
    body: JSON.stringify(employee),
  });

// Get all employee records.
export const listEmployees = () =>
  call("/api/hr/employees");