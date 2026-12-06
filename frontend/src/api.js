const baseUrl = "";

export async function apiRequest(path, options = {}) {
  const method = options.method || "GET";
  const config = {
    method,
    credentials: "same-origin",
    signal: options.signal,
    headers: { Accept: "application/json", ...(options.headers || {}) }
  };

  if (options.body !== undefined) {
    config.headers["Content-Type"] = "application/json";
    config.body = JSON.stringify(options.body);
  }

  const response = await fetch(`${baseUrl}${path}`, config);

  if (response.redirected && response.url.includes("/login")) {
    window.location.hash = "#/login";
  }

  if (response.status === 204) return null;

  if (path === "/api/auth/session" && response.status === 401) return null;

  const text = await response.text();
  let data = null;
  if (text) {
    try {
      data = JSON.parse(text);
    } catch (_) {
      data = { mensaje: text };
    }
  }

  if (response.type === "opaqueredirect" || (text && text.trimStart().startsWith("<!DOCTYPE"))) {
    window.location.hash = "#/login";
    throw new Error("La sesión caducó. Inicia sesión nuevamente.");
  }

  if (!response.ok) {
    const message = data?.mensaje || data?.error || data?.message || `HTTP ${response.status}`;
    const error = new Error(message);
    error.status = response.status;
    if (response.status === 401) {
      error.code = "SESSION_EXPIRED";
      window.__miparqueoSessionExpired = true;
      window.dispatchEvent(new CustomEvent("miparqueo:session-expired", {
        detail: "La sesión caducó. Inicia sesión nuevamente."
      }));
      window.location.hash = "#/login";
    }
    if (response.status === 403) error.code = "FORBIDDEN";
    throw error;
  }

  return data;
}

export const api = {
  auth: {
    session: () => apiRequest("/api/auth/session"),
    login: (body) => apiRequest("/api/auth/login", { method: "POST", body }),
    register: (body) => apiRequest("/api/auth/register", { method: "POST", body }),
    logout: () => apiRequest("/api/auth/logout", { method: "POST" })
  },
  client: {
    dashboard: () => apiRequest("/api/client/dashboard"),
    profile: (body) => apiRequest("/api/client/profile", { method: "PUT", body }),
    disponibilidad: (horaInicio, horaFin) => apiRequest(`/api/client/disponibilidad?horaInicio=${encodeURIComponent(horaInicio)}&horaFin=${encodeURIComponent(horaFin)}`),
    deleteVehicle: (id) => apiRequest(`/api/client/vehicles/${id}/physical`, { method: "DELETE" }),
    deleteReservation: (id) => apiRequest(`/api/client/reservas/${id}/physical`, { method: "DELETE" })
  },
  vehicles: {
    list: () => apiRequest("/api/vehiculos"),
    create: (body) => apiRequest("/api/vehiculos", { method: "POST", body }),
    update: (id, body) => apiRequest(`/api/vehiculos/${id}`, { method: "PUT", body }),
    deactivate: (id) => apiRequest(`/api/vehiculos/${id}`, { method: "DELETE" })
  },
  reservations: {
    list: () => apiRequest("/api/reservas"),
    create: (body) => apiRequest("/api/reservas", { method: "POST", body }),
    extend: (id, horaFin) => apiRequest(`/api/reservas/${id}`, { method: "PUT", body: { horaFin } }),
    cancel: (id) => apiRequest(`/api/reservas/${id}`, { method: "DELETE" })
  },
  admin: {
    dashboard: () => apiRequest("/api/admin/dashboard"),
    occupancy: () => apiRequest("/api/admin/ocupacion"),
    updateOccupancy: (id, estado) => apiRequest(`/api/admin/ocupacion/puestos/${id}`, { method: "PUT", body: { estado } }),
    movements: () => apiRequest("/api/admin/movimientos"),
    registerEntry: (body) => apiRequest("/api/admin/movimientos/ingreso", { method: "POST", body }),
    confirmEntry: (id) => apiRequest(`/api/admin/movimientos/reservas/${id}/ingreso`, { method: "POST", body: {} }),
    deleteReservation: (id) => apiRequest(`/api/admin/movimientos/reservas/${id}`, { method: "DELETE" }),
    registerExit: (body) => apiRequest("/api/admin/movimientos/salida", { method: "POST", body }),
    simulatedAccess: (body) => apiRequest("/api/admin/movimientos/acceso-simulado", { method: "POST", body }),
    payments: () => apiRequest("/api/admin/pagos"),
    markPaid: (id, metodo) => apiRequest(`/api/admin/pagos/${id}/marcar`, { method: "POST", body: metodo ? { metodo } : {} }),
    alerts: () => apiRequest("/api/admin/alertas"),
    createAlert: (body) => apiRequest("/api/admin/alertas", { method: "POST", body }),
    resolveAlert: (id) => apiRequest(`/api/admin/alertas/${id}/resolver`, { method: "POST", body: {} }),
    loyalty: () => apiRequest("/api/admin/fidelizacion"),
    locateVehicle: (placa, signal) => apiRequest(`/api/admin/vehiculos/ubicacion?placa=${encodeURIComponent(placa)}`, { signal }),
    users: {
      list: () => apiRequest("/api/usuarios"),
      get: (id) => apiRequest(`/api/usuarios/${id}`),
      create: (body) => apiRequest("/api/usuarios", { method: "POST", body }),
      update: (id, body) => apiRequest(`/api/usuarios/${id}`, { method: "PUT", body }),
      deactivate: (id) => apiRequest(`/api/usuarios/${id}`, { method: "DELETE" }),
      deletePhysical: (id) => apiRequest(`/api/usuarios/${id}/physical`, { method: "DELETE" })
    }
  }
};
