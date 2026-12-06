import React, { useEffect, useState } from "react";
import { api } from "../api";
import PanelLayout from "../components/PanelLayout.jsx";
import { Loading, Notice, Panel, StatCard, Table } from "../components/UI.jsx";

export default function PaymentsPage() {
  const [data, setData] = useState(null);
  const [error, setError] = useState("");
  async function load() { try { setData(await api.admin.payments()); setError(""); } catch (exception) { setError(exception.message); } }
  useEffect(() => { load(); }, []);
  async function markPaid(id, metodo) { try { await api.admin.markPaid(id, metodo); await load(); } catch (exception) { setError(exception.message); } }

  const rows = (data?.pagos || []).map((payment) => <tr key={payment.id}><td>{payment.referencia}</td><td>{payment.reserva}</td><td>{payment.metodo}</td><td>{payment.valor}</td><td>{payment.fecha}</td><td><span className={`tag ${payment.estado?.toUpperCase() === "PAGADO" ? "success" : "warning"}`}>{payment.estado}</span>{payment.estado?.toUpperCase() !== "PAGADO" && <div className="payment-action"><select id={`method-${payment.id}`} defaultValue="Efectivo"><option>Efectivo</option><option>Tarjeta</option><option>Transferencia</option></select><button className="text-button" type="button" onClick={() => markPaid(payment.id, document.getElementById(`method-${payment.id}`)?.value)}>Confirmar</button></div>}</td></tr>);

  return (
    <PanelLayout title="Pagos" eyebrow="Finanzas" description="Recaudos y transacciones del parqueadero.">
      <Notice type="error">{error}</Notice>{!data && !error && <Loading />}
      {data && <><section className="stat-grid"><StatCard label="Recaudo pagado" value={data.recaudo} small="Acumulado en los últimos registros" accent /><StatCard label="Transacciones" value={data.transacciones} small={`${data.pagosPendientes} pendientes`} /><StatCard label="Ticket promedio" value={data.ticketPromedio} small="Sobre registros recientes" /></section><Panel title="Transacciones"><Table columns={["Referencia", "Reserva", "Método", "Valor", "Fecha", "Estado"]} rows={rows} /></Panel></>}
    </PanelLayout>
  );
}
