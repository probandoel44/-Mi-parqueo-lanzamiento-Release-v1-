import React, { useEffect, useState } from "react";
import { api } from "../api";
import PanelLayout from "../components/PanelLayout.jsx";
import { Loading, Notice, Panel, StatCard, Table } from "../components/UI.jsx";

export default function MovementsPage() {
  const [data, setData] = useState(null);
  const [vehicles, setVehicles] = useState([]);
  const [error, setError] = useState("");

  async function load() {
    try {
      const [movements, vehicleList] = await Promise.all([api.admin.movements(), api.vehicles.list()]);
      setData(movements);
      setVehicles(vehicleList);
      setError("");
    }
    catch (exception) { setError(exception.message); }
  }
  useEffect(() => { load(); }, []);

  async function submit(event, action) {
    event.preventDefault();
    const form = new FormData(event.currentTarget);
    try {
      if (action === "entry") await api.admin.registerEntry({ placa: form.get("placa"), tipoVehiculo: form.get("tipoVehiculo"), usuarioCliente: form.get("usuarioCliente") });
      if (action === "exit") await api.admin.registerExit({ placa: form.get("placaSalida"), metodo: form.get("metodo") });
      if (action === "simulator") await api.admin.simulatedAccess({ lectura: form.get("lectura"), tipoLectura: form.get("tipoLectura"), operacion: form.get("operacion"), metodoPago: form.get("metodoPago") });
      event.currentTarget.reset();
      await load();
    } catch (exception) { setError(exception.message); }
  }

  const movementRows = (data?.movimientos || []).map((movement) => <tr key={movement.id}><td><strong>{movement.placa}</strong></td><td>{movement.tipoVehiculo}</td><td>{movement.usuarioCliente}</td><td>{movement.puestoCodigo}</td><td>{movement.ingreso}</td><td>{movement.salida || "-"}</td><td>{movement.estado}</td></tr>);
  async function deleteReservation(reservationId) {
    if (!window.confirm("¿Eliminar permanentemente esta reserva?")) return;
    try { await api.admin.deleteReservation(reservationId); await load(); }
    catch (exception) { setError(exception.message); }
  }

  async function deactivateVehicle(vehicleId) {
    if (!window.confirm("¿Eliminar este vehículo registrado?")) return;
    try { await api.vehicles.deactivate(vehicleId); await load(); }
    catch (exception) { setError(exception.message); }
  }

  const pendingRows = (data?.reservasPendientes || []).map((reservation) => <tr key={reservation.id}><td>{reservation.codigo}</td><td>{reservation.vehiculo?.placa}</td><td>{reservation.espacio?.codigo}</td><td>{reservation.horaInicio}</td><td><button className="primary-button" type="button" onClick={async () => { try { await api.admin.confirmEntry(reservation.id); await load(); } catch (e) { setError(e.message); } }}>Confirmar ingreso</button> <button className="text-button danger-button" type="button" onClick={() => deleteReservation(reservation.id)}>Eliminar</button></td></tr>);
  const reservationRows = (data?.reservas || []).map((reservation) => <tr key={reservation.id}><td>{reservation.codigo}</td><td>{reservation.vehiculo?.placa}</td><td>{reservation.espacio?.codigo}</td><td>{reservation.horaInicio}</td><td>{reservation.estado}</td><td><button className="text-button danger-button" type="button" onClick={() => deleteReservation(reservation.id)}>Eliminar</button></td></tr>);
  const vehicleRows = vehicles.map((vehicle) => <tr key={vehicle.id}><td><strong>{vehicle.placa}</strong></td><td>{vehicle.tipoVehiculo}</td><td>{vehicle.marca || "-"}</td><td>{vehicle.modelo || "-"}</td><td>{vehicle.color || "-"}</td><td><button className="text-button danger-button" type="button" onClick={() => deactivateVehicle(vehicle.id)}>Eliminar</button></td></tr>);

  return (
    <PanelLayout title="Movimientos Recientes" eyebrow="Operación" description="Historial de ingresos, salidas, reservas y actividades del parqueadero.">
      <Notice type="error">{error}</Notice>
      {!data && !error && <Loading />}
      {data && (
        <>
          <section className="stat-grid"><StatCard label="Vehículos dentro" value={data.ingresosActivos} accent /><StatCard label="Puestos libres" value={data.puestosDisponibles} /></section>
          <section className="operation-grid">
            <Panel title="Registrar ingreso">
              <form className="stack-form" onSubmit={(event) => submit(event, "entry")}>
                <label>Placa<input name="placa" maxLength="10" required /></label>
                <label>Tipo<select name="tipoVehiculo"><option value="automovil">Automóvil</option><option value="motocicleta">Motocicleta</option><option value="camioneta">Camioneta</option><option value="otro">Otro</option></select></label>
                <label>Cliente<select name="usuarioCliente" required><option value="" disabled>Selecciona un cliente</option>{data.clientes.map((client) => <option key={client.id} value={client.correo}>{client.nombre} {client.apellido}</option>)}</select></label>
                <button className="primary-button" type="submit">Registrar ingreso</button>
              </form>
            </Panel>
            <Panel title="Registrar salida">
              <form className="stack-form" onSubmit={(event) => submit(event, "exit")}>
                <label>Placa<input name="placaSalida" maxLength="10" required /></label>
                <label>Método<select name="metodo"><option value="Efectivo">Efectivo</option><option value="Tarjeta">Tarjeta</option><option value="Transferencia">Transferencia</option></select></label>
                <button className="primary-button" type="submit">Registrar salida</button>
              </form>
            </Panel>
          </section>
          <Panel title="Reservas pendientes"><Table columns={["Código", "Vehículo", "Espacio", "Inicio", "Acción"]} rows={pendingRows} empty="No hay reservas pendientes de ingreso." /></Panel>
          <Panel title="Todas las reservas"><Table columns={["Código", "Vehículo", "Espacio", "Inicio", "Estado", "Acción"]} rows={reservationRows} empty="No hay reservas registradas." /></Panel>
          <Panel title="Vehículos registrados"><Table columns={["Placa", "Tipo", "Marca", "Modelo", "Color", "Acción"]} rows={vehicleRows} empty="No hay vehículos registrados." /></Panel>
          <Panel title="Movimientos recientes"><Table columns={["Placa", "Tipo", "Cliente", "Espacio", "Ingreso", "Salida", "Estado"]} rows={movementRows} /></Panel>
          <details className="panel control-panel"><summary>Simulador de lectura</summary><form className="inline-form" onSubmit={(event) => submit(event, "simulator")}><label>Lectura<input name="lectura" required /></label><label>Tipo<select name="tipoLectura"><option value="PLACA">Placa</option><option value="QR">Código QR</option></select></label><label>Operación<select name="operacion"><option value="ENTRADA">Entrada</option><option value="SALIDA">Salida</option></select></label><label>Método<select name="metodoPago"><option value="Efectivo">Efectivo</option><option value="Tarjeta">Tarjeta</option></select></label><button className="primary-button" type="submit">Procesar</button></form></details>
        </>
      )}
    </PanelLayout>
  );
}
