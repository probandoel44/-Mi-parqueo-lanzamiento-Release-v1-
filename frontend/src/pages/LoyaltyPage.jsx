import React, { useEffect, useState } from "react";
import { api } from "../api";
import PanelLayout from "../components/PanelLayout.jsx";
import { Loading, Notice, Panel, StatCard, Table } from "../components/UI.jsx";

export default function LoyaltyPage() {
  const [data, setData] = useState(null);
  const [error, setError] = useState("");
  useEffect(() => { let active = true; const controller = new AbortController(); api.admin.loyalty().then((result) => { if (active) setData(result); }).catch((exception) => { if (active) setError(exception.message); }); return () => { active = false; controller.abort(); }; }, []);
  const rows = (data?.clientes || []).map((client) => <tr key={client.id}><td><strong>{client.nombre} {client.apellido}</strong><small>{client.correo}</small></td><td>{client.puntos} pts</td><td>{client.visitas}</td><td>{client.nivel}</td></tr>);
  return (
    <PanelLayout title="Fidelización" eyebrow="Clientes" description="Consulta los puntos y niveles registrados.">
      <Notice type="error">{error}</Notice>{!data && !error && <Loading />}
      {data && <><section className="stat-grid loyalty-stat-grid"><StatCard label="Clientes" value={data.miembrosActivos} accent /><StatCard label="Visitas" value={data.visitasTotales} /><StatCard label="Puntos acumulados" value={data.puntosTotales} /><StatCard label="Miembros activos" value={data.miembrosActivos} /></section><Panel title="Miembros"><Table columns={["Cliente", "Puntos", "Visitas", "Nivel"]} rows={rows} /></Panel></>}
    </PanelLayout>
  );
}
