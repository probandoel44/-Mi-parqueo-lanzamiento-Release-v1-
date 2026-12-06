import React, { useEffect, useState } from "react";
import { api } from "../api";
import PanelLayout from "../components/PanelLayout.jsx";
import { Loading, Notice, Panel } from "../components/UI.jsx";

export default function AlertsPage() {
  const [data, setData] = useState(null);
  const [error, setError] = useState("");
  async function load() { try { setData(await api.admin.alerts()); setError(""); } catch (exception) { setError(exception.message); } }
  useEffect(() => { load(); }, []);

  async function create(event) {
    event.preventDefault(); const form = new FormData(event.currentTarget);
    try { await api.admin.createAlert({ titulo: form.get("titulo"), mensaje: form.get("mensaje"), nivel: form.get("nivel") }); event.currentTarget.reset(); await load(); }
    catch (exception) { setError(exception.message); }
  }
  async function resolve(id) { try { await api.admin.resolveAlert(id); await load(); } catch (exception) { setError(exception.message); } }

  return (
    <PanelLayout title="Alertas" eyebrow="Incidencias" description="Novedades que requieren atención.">
      <Notice type="error">{error}</Notice>{!data && !error && <Loading />}
      {data && <><section className="stat-grid"><article className="stat-card accent"><span>Alertas pendientes</span><strong>{data.pendientes}</strong></article></section>
        <details className="panel control-panel"><summary>Registrar alerta</summary><form className="inline-form" onSubmit={create}><label>Título<input name="titulo" maxLength="180" required /></label><label>Detalle<input name="mensaje" maxLength="1000" required /></label><label>Nivel<select name="nivel"><option value="INFO">Informativa</option><option value="ADVERTENCIA">Advertencia</option><option value="CRITICA">Crítica</option></select></label><button className="primary-button" type="submit">Guardar alerta</button></form></details>
        <section className="alert-list">{data.pendientesLista.map((alert) => <article key={alert.id} className={`alert-item ${alert.nivel === "CRITICA" ? "critical" : ""}`}><span className="alert-icon">!</span><div><strong>{alert.titulo}</strong><p>{alert.mensaje}</p><small>{alert.fecha}</small></div><button className="text-button" type="button" onClick={() => resolve(alert.id)}>Resolver</button></article>)}</section>
        <Panel title="Alertas resueltas"><ul className="resolved-alerts">{data.resueltas.map((alert) => <li key={alert.id}><strong>{alert.titulo}</strong><span>{alert.mensaje}</span><small>{alert.fecha}</small></li>)}</ul></Panel>
      </>}
    </PanelLayout>
  );
}
