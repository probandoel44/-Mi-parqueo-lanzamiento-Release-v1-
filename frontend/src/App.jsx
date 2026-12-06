import React, { useEffect } from "react";
import { Navigate, Route, Routes, useLocation } from "react-router-dom";
import LoginPage from "./pages/LoginPage.jsx";
import ClientPage from "./pages/ClientPage.jsx";
import DashboardPage from "./pages/DashboardPage.jsx";
import OccupancyPage from "./pages/OccupancyPage.jsx";
import MovementsPage from "./pages/MovementsPage.jsx";
import PaymentsPage from "./pages/PaymentsPage.jsx";
import AlertsPage from "./pages/AlertsPage.jsx";
import LoyaltyPage from "./pages/LoyaltyPage.jsx";
import VehicleLocationPage from "./pages/VehicleLocationPage.jsx";
import UsersPage from "./pages/UsersPage.jsx";
import { api } from "./api";
import { useAppState } from "./state/AppState.jsx";

export default function App() {
  const { state, dispatch } = useAppState();
  const location = useLocation();

  useEffect(() => {
    let active = true;
    api.auth.session()
      .then((session) => { if (active) dispatch({ type: session ? "session/set" : "session/clear", payload: session || undefined }); })
      .catch(() => { if (active) dispatch({ type: "session/clear" }); });
    return () => { active = false; };
  }, [dispatch]);

  const session = state.session;
  const isAdmin = session?.rol === 1;

  useEffect(() => {
    if (location.pathname !== "/login" && session === null) {
      // La sesión se resuelve mediante /api/auth/session.
    }
  }, [location.pathname, session]);

  return (
    <Routes>
      <Route path="/login" element={<LoginPage />} />
      <Route path="/cliente" element={<ClientPage />} />
      <Route path="/cliente/:section" element={<ClientPage />} />
      <Route path="/dashboard" element={<DashboardPage />} />
      <Route path="/ocupacion" element={<OccupancyPage />} />
      <Route path="/movimientos" element={<MovementsPage />} />
      <Route path="/pagos" element={<PaymentsPage />} />
      <Route path="/alertas" element={<AlertsPage />} />
      <Route path="/fidelizacion" element={<LoyaltyPage />} />
      <Route path="/vehiculos" element={<VehicleLocationPage />} />
      <Route path="/usuarios" element={<UsersPage />} />
      <Route path="/usuarios/nuevo" element={<UsersPage mode="form" />} />
      <Route path="/usuarios/:id" element={<UsersPage mode="form" />} />
      <Route path="*" element={<Navigate to="/login" replace />} />
    </Routes>
  );
}
