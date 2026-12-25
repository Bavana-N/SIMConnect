
/* SIMConnect API client */
(() => {
  "use strict";

  const API_BASE_URL = "/api";

  async function getCsrfToken() {
    const response = await fetch("/api/csrf");

    if (!response.ok) {
      throw new Error("Unable to get security token.");
    }

    return await response.json();
  }

  async function apiRequest(endpoint, options = {}) {
    const method = (options.method || "GET").toUpperCase();

    const headers = {
      "Content-Type": "application/json",
      ...(options.headers || {})
    };

    if (!["GET", "HEAD", "OPTIONS", "TRACE"].includes(method)) {
      const csrf = await getCsrfToken();
      headers[csrf.headerName] = csrf.token;
    }

    let response;

    try {
      response = await fetch(`${API_BASE_URL}${endpoint}`, {
        ...options,
        method,
        headers,
        credentials: "same-origin"
      });
    } catch (error) {
      throw new Error(
        "Cannot reach SIMConnect server. Start the Spring Boot application and try again."
      );
    }

    const text = await response.text();
    let data = null;

    if (text) {
      try {
        data = JSON.parse(text);
      } catch {
        data = text;
      }
    }

    if (!response.ok) {
      const message = data && typeof data === "object"
        ? (data.message || data.error || data.detail)
        : data;

      throw new Error(message || `Request failed (${response.status}).`);
    }

    return data;
  }

  const post = (url, payload) => apiRequest(url, {
    method: "POST",
    body: JSON.stringify(payload)
  });

  window.SIMConnectAPI = {
    validateSim: (data) => post("/sims/validate", {
      simNumber: data.simNumber.trim(),
      serviceNumber: data.serviceNumber.trim()
    }),

    validateBasicDetails: (data) => post("/customers/basic-validation", {
      email: data.email.trim(),
      dob: data.dob
    }),

    validatePersonalDetails: (data) => post("/customers/personal-validation", {
      firstName: data.firstName.trim(),
      lastName: data.lastName.trim(),
      confirmEmail: data.confirmEmail.trim()
    }),

    updateAddress: (data) => apiRequest("/customers/address", {
      method: "PUT",
      body: JSON.stringify({
        uniqueIdNumber: data.uniqueIdNumber.trim(),
        address: data.address.trim(),
        city: data.city.trim(),
        pincode: data.pincode.trim(),
        state: data.state.trim()
      })
    }),

    validateIdentity: (data) => post("/customers/id-validation", {
      uniqueIdNumber: data.uniqueIdNumber.trim(),
      firstName: data.firstName.trim(),
      lastName: data.lastName.trim(),
      dateOfBirth: data.dateOfBirth
    }),

    getOffers: () => apiRequest("/offers")
  };
})();
