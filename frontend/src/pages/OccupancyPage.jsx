import React, { useEffect, useState } from "react";
import { api } from "../api";
import PanelLayout from "../components/PanelLayout.jsx";
import { Loading, Notice, Panel, StatCard } from "../components/UI.jsx";

export default function OccupancyPage() {
  const [data, setData] = useState(null);
  const [error, setError] = useState("");
  const [selectedId, setSelectedId] = useState("");
  const [status, setStatus] = useState("disponible");

  async function load() {
    try { setData(await api.admin.occupancy()); setError(""); }
    catch (exception) { setError(exception.message); }
  }

  useEffect(() => { load(); }, []);

  async function update(event) {
    event.preventDefault();
    try { await api.admin.updateOccupancy(Number(selectedId), status); await load(); }
    catch (exception) { setError(exception.message); }
  }

  return (
    <PanelLayout title="Estado de Ocupación" eyebrow="Monitoreo" description="Disponibilidad actual del parqueadero.">
      <Notice type="error">{error}</Notice>
      {!data && !error && <Loading />}
      {data && (
        <>
          <section className="stat-grid">
            <StatCard label="Ocupación" value={`${Math.round(data.porcentajeOcupacion || 0)}%`} small={`${data.puestosOcupados} de ${data.totalPuestos} puestos`} accent />
            <StatCard label="Disponibles" value={data.puestosDisponibles} />
            <StatCard label="Reservados" value={data.puestosReservados} />
          </section>
          <Panel title="Puestos del parqueadero">
            <div className="legend"><span><i></i> Disponible</span><span><i className="busy"></i> Ocupado</span><span><i className="reserved"></i> Reservado</span><span><i className="maintenance"></i> Mantenimiento</span></div>
            <div className="parking-grid">
              {data.puestos.map((spot) => <span key={spot.id} className={`spot ${spot.estado === "ocupado" ? "busy" : spot.estado === "reservado" ? "reserved" : spot.estado === "mantenimiento" ? "maintenance" : ""}`} title={`${spot.zona || ""} - ${spot.estado}`}>{spot.codigo}</span>)}
            </div>
          </Panel>
          <details className="panel control-panel"><summary>Actualizar disponibilidad de un puesto</summary>
            <form className="inline-form" onSubmit={update}>
              <label>Puesto<select value={selectedId} onChange={(event) => setSelectedId(event.target.value)} required><option value="" disabled>Selecciona un puesto</option>{data.puestos.filter((spot) => spot.estado !== "ocupado").map((spot) => <option key={spot.id} value={spot.id}>{spot.codigo} - {spot.estado}</option>)}</select></label>
              <label>Nuevo estado<select value={status} onChange={(event) => setStatus(event.target.value)}><option value="disponible">Disponible</option><option value="mantenimiento">Mantenimiento</option></select></label>
              <button className="primary-button" type="submit">Guardar estado</button>
            </form>
          </details>
        </>
      )}
    </PanelLayout>
  );
}
