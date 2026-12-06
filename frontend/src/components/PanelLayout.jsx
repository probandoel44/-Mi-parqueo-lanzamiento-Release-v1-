import React from "react";
import { NavLink, useLocation } from "react-router-dom";
import { api } from "../api";
import { useAppState } from "../state/AppState.jsx";

export default function PanelLayout({ kind = "admin", title, eyebrow, description, children }) {
  const { dispatch } = useAppState();
  const location = useLocation();
  const adminLinks = [
    ["/dashboard", "Dashboard"], ["/ocupacion", "Ocupación"], ["/movimientos", "Movimientos"],
    ["/alertas", "Alertas"], ["/pagos", "Pagos"], ["/vehiculos", "Vehículos"],
    ["/fidelizacion", "Fidelización"], ["/usuarios", "Usuarios"]
  ];
  const clientLinks = [
    ["/cliente", "Inicio"], ["/cliente/espacios", "Espacios libres"], ["/cliente/vehiculos", "Mis vehículos"],
    ["/cliente/reservas", "Mis reservas"], ["/cliente/estancias", "Mis estancias"], ["/cliente/pagos", "Mis pagos"]
  ];
  const links = kind === "admin" ? adminLinks : clientLinks;

  async function logout() {
    try { await api.auth.logout(); } catch (_) {}
    dispatch({ type: "session/clear" });
    window.location.hash = "#/login";
  }

  return (
    <div className="app-shell">
      <aside className="sidebar">
        <h2>MiParqueo</h2>
        <nav aria-label={kind === "admin" ? "Navegación administrativa" : "Navegación del cliente"}>
          <ul>{links.map(([path, label]) => (
            <li key={path}><NavLink className={({ isActive }) => isActive ? "active" : undefined} to={path}>{label}</NavLink></li>
          ))}</ul>
        </nav>
        <button className="sidebar-logout" type="button" onClick={logout} aria-label="Cerrar sesión">Cerrar sesión</button>
      </aside>
      <main className="page-content">
        {title && <header className="page-header"><div>{eyebrow && <span className="eyebrow">{eyebrow}</span>}<h1>{title}</h1>{description && <p>{description}</p>}</div></header>}
        {children}
      </main>
    </div>
  );
}
