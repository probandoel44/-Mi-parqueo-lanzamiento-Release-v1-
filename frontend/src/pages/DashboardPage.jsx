import React, { useEffect, useState } from "react";
import { api } from "../api";
import PanelLayout from "../components/PanelLayout.jsx";
import { Loading, Notice, Panel, StatCard, Table } from "../components/UI.jsx";

export default function DashboardPage() {
  const [data, setData] = useState(null);
  const [error, setError] = useState("");

  useEffect(() => {
    const controller = new AbortController();
    api.admin.dashboard()
      .then(setData)
      .catch((exception) => setError(exception.message));
    return () => controller.abort();
  }, []);

  const rows = (data?.movimientos || []).map((movement) => (
    <tr key={movement.id}><td><strong>{movement.placa}</strong></td><td>{movement.tipoVehiculo}</td><td>{movement.ingreso}</td><td>{movement.salida || "-"}</td><td>{movement.puestoCodigo}</td><td>{movement.estado}</td></tr>
  ));

  return (
    <PanelLayout title="Dashboard" eyebrow="Administración" description="Resumen general de la operación del parqueadero.">
      <Notice type="error">{error}</Notice>
      {!data && !error && <Loading />}
      {data && (
        <>
          <section className="stat-grid dashboard-stat-grid">
            <StatCard label="Puestos ocupados" value={data.puestosOocupados ?? data.puestosOcupados} small="Vehículos dentro" accent />
            <StatCard label="Disponibles" value={data.puestosDisponibles} />
            <StatCard label="Reservados" value={data.puestosReservados} />
            <StatCard label="Ingresos activos" value={data.ingresosActivos} />
          </section>
          <section className="dashboard-finance">
            <span>Recaudo confirmado</span>
            <strong>{data.recaudo ?? 0}</strong>
            <small>Pagos con estado confirmado</small>
          </section>
          <Panel title="Movimientos recientes" subtitle="Ingresos y salidas registrados">
            <Table columns={["Placa", "Tipo", "Ingreso", "Salida", "Espacio", "Estado"]} rows={rows} />
          </Panel>
        </>
      )}
    </PanelLayout>
  );
}
