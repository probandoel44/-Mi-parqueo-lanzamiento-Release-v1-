import React, { useEffect, useRef, useState } from "react";
import { useParams } from "react-router-dom";
import { api } from "../api";
import { useAppState } from "../state/AppState.jsx";
import PanelLayout from "../components/PanelLayout.jsx";
import { Notice, Loading, Panel, StatCard, Table } from "../components/UI.jsx";

export default function ClientPage() {
  const { section } = useParams();
  const { state, dispatch } = useAppState();
  const [dashboard, setDashboard] = useState(null);
  const [error, setError] = useState("");
  const [loading, setLoading] = useState(true);
  const [profileName, setProfileName] = useState("");
  const [profileSurname, setProfileSurname] = useState("");
  const [reservationVehicleId, setReservationVehicleId] = useState("");
  const [reservationSpaceId, setReservationSpaceId] = useState("");
  const [reservationStart, setReservationStart] = useState(() => {
    const date = new Date(); date.setSeconds(0, 0);
    const pad = (value) => String(value).padStart(2, "0");
    return `${date.getFullYear()}-${pad(date.getMonth() + 1)}-${pad(date.getDate())}T${pad(date.getHours())}:${pad(date.getMinutes())}`;
  });
  const [reservationEnd, setReservationEnd] = useState(() => {
    const date = new Date(Date.now() + 60 * 60 * 1000); date.setSeconds(0, 0);
    const pad = (value) => String(value).padStart(2, "0");
    return `${date.getFullYear()}-${pad(date.getMonth() + 1)}-${pad(date.getDate())}T${pad(date.getHours())}:${pad(date.getMinutes())}`;
  });
  const [reservationSuccess, setReservationSuccess] = useState("");
  const firstVehicleInput = useRef(null);

  useEffect(() => {
    const controller = new AbortController();
    setLoading(true);
    api.client.dashboard()
      .then((data) => {
        if (controller.signal.aborted) return;
        setDashboard(data);
        setProfileName(data.profile?.nombre || "");
        setProfileSurname(data.profile?.apellido || "");
        dispatch({ type: "vehicles/set", payload: data.vehiculos || [] });
        dispatch({ type: "reservations/set", payload: data.reservas || [] });
        dispatch({ type: "notifications/set", payload: data.notificaciones || [] });
        setError("");
      })
      .catch((exception) => { if (!controller.signal.aborted) setError(exception.message); })
      .finally(() => { if (!controller.signal.aborted) setLoading(false); });
    return () => controller.abort();
  }, [dispatch]);

  useEffect(() => {
    const controller = new AbortController();
    if (!reservationStart || !reservationEnd) return () => controller.abort();
    const start = new Date(reservationStart);
    const end = new Date(reservationEnd);
    const durationMs = end.getTime() - start.getTime();
    if (!Number.isFinite(durationMs) || durationMs < 60 * 1000 || durationMs > 30 * 24 * 60 * 60 * 1000) {
      setError("La reserva debe durar entre 1 minuto y 30 días.");
      return () => controller.abort();
    }
    const horaInicio = `${reservationStart}:00`;
    const horaFin = `${reservationEnd}:00`;
    api.client.disponibilidad(horaInicio, horaFin)
      .then((spaces) => {
        if (controller.signal.aborted) return;
        dispatch({ type: "spaces/set", payload: Array.isArray(spaces) ? spaces : [] });
        if (Array.isArray(spaces) && spaces.length === 0) setError("No hay espacios disponibles para este horario.");
        else setError("");
      })
      .catch((exception) => {
        if (controller.signal.aborted) return;
        if (exception.code === "SESSION_EXPIRED") setError("La sesión caducó. Inicia sesión nuevamente.");
        else if (exception.code === "FORBIDDEN") setError("Esta sección requiere una cuenta cliente.");
        else if (exception instanceof TypeError) setError("No fue posible conectar con el servicio. Verifica la conexión.");
        else setError(exception.message);
      });
    return () => controller.abort();
  }, [dispatch, reservationStart, reservationEnd]);

  async function saveProfile(event) {
    event.preventDefault();
    try {
      const profile = await api.client.profile({ nombre: profileName, apellido: profileSurname });
      setDashboard((current) => current ? { ...current, profile } : current);
      setError("");
    } catch (exception) { setError(exception.message); }
  }

  async function createVehicle(event) {
    event.preventDefault();
    const form = new FormData(event.currentTarget);
    try {
      const vehicle = await api.vehicles.create({
        placa: form.get("placa"), tipo: form.get("tipo"), marca: form.get("marca"),
        modelo: form.get("modelo"), color: form.get("color")
      });
      dispatch({ type: "vehicles/upsert", payload: vehicle });
      event.currentTarget.reset();
      firstVehicleInput.current?.focus();
    } catch (exception) { setError(exception.message); }
  }

  function clearVehicleForm(event) {
    event.preventDefault();
    const form = event.currentTarget.closest("form");
    form?.reset();
    firstVehicleInput.current?.focus();
  }

  async function deleteVehicle(vehicleId) {
    if (!window.confirm("¿Eliminar permanentemente este vehículo y sus reservas relacionadas?")) return;
    try {
      await api.client.deleteVehicle(vehicleId);
      dispatch({ type: "vehicles/remove", payload: vehicleId });
      setReservationSuccess("Vehículo eliminado correctamente.");
      setError("");
    } catch (exception) {
      setError(exception.message);
    }
  }

  async function deleteReservation(reservationId) {
    if (!window.confirm("¿Eliminar permanentemente esta reserva?")) return;
    try {
      await api.client.deleteReservation(reservationId);
      dispatch({ type: "reservations/remove", payload: reservationId });
      setReservationSuccess("Reserva eliminada correctamente.");
      setError("");
    } catch (exception) {
      setError(exception.message);
    }
  }

  async function createReservation(event) {
    event.preventDefault();
    setError("");
    setReservationSuccess("");
    if (!reservationVehicleId || !reservationSpaceId) {
      setError("Selecciona un vehículo y un espacio disponible.");
      return;
    }
    try {
      const reservation = await api.reservations.create({
        vehiculoId: Number(reservationVehicleId),
        puestoId: Number(reservationSpaceId),
        horaInicio: `${reservationStart}:00`,
        horaFin: `${reservationEnd}:00`
      });
      dispatch({ type: "reservations/upsert", payload: reservation });
      setReservationSuccess("Reserva agregada correctamente.");
    } catch (exception) {
      setError(exception.message);
    }
  }

  return (
    <PanelLayout kind="client" title="Tu parqueo" eyebrow="Portal del cliente" description={dashboard ? `Bienvenido, ${dashboard.profile?.nombre || ""} ${dashboard.profile?.apellido || ""}.` : "Carga de datos del cliente."}>
      {loading && <Loading />}
      <Notice type="error">{error}</Notice>
      <Notice type="success">{reservationSuccess}</Notice>
      {!loading && dashboard && (
        <>
          <section className="stat-grid">
            <StatCard label="Visitas completadas" value={dashboard.visitas} accent />
            <StatCard label="Puntos" value={dashboard.puntos} />
            <StatCard label="Espacios disponibles" value={dashboard.espaciosDisponibles} />
          </section>

          {(!section || section === "perfil") && (
            <Panel title="Mi perfil" subtitle="El nombre que verá el administrador junto a tus vehículos.">
              <form className="inline-form" onSubmit={saveProfile}>
                <label>Nombre<input value={profileName} onChange={(event) => setProfileName(event.target.value)} maxLength="80" required /></label>
                <label>Apellido<input value={profileSurname} onChange={(event) => setProfileSurname(event.target.value)} maxLength="80" required /></label>
                <button className="primary-button" type="submit">Guardar nombre</button>
              </form>
            </Panel>
          )}

          {(!section || section === "espacios") && (
            <Panel title="Espacios disponibles" subtitle="Disponibilidad actualizada desde el parqueadero." id="espacios">
              <div className="parking-grid">
                {state.spaces.map((spot) => <span className="spot" key={spot.id}>{spot.codigo}</span>)}
                {state.spaces.length === 0 && <p className="empty-state">No hay espacios disponibles en este momento.</p>}
              </div>
            </Panel>
          )}

          {(!section || section === "vehiculos") && (
            <Panel title="Mis vehículos" subtitle="Registra las placas que usas para reservar.">
              <form className="inline-form vehicle-form" onSubmit={createVehicle}>
                <label>Placa<input ref={firstVehicleInput} name="placa" maxLength="10" required placeholder="ABC123" /></label>
                <label>Tipo<select name="tipo"><option value="automovil">Automóvil</option><option value="motocicleta">Motocicleta</option><option value="camioneta">Camioneta</option><option value="otro">Otro</option></select></label>
                <label>Marca<input name="marca" maxLength="50" /></label>
                <label>Modelo<input name="modelo" maxLength="50" /></label>
                <label>Color<input name="color" maxLength="30" /></label>
                <button className="primary-button" type="submit">Agregar vehículo</button>
                <button className="outline-button" type="button" onClick={clearVehicleForm}>Limpiar</button>
              </form>
              <Table columns={["Placa", "Tipo", "Marca", "Modelo", "Color", "Acciones"]} rows={state.vehicles.map((vehicle) => (
                <tr key={vehicle.id}><td><strong>{vehicle.placa}</strong></td><td>{vehicle.tipoVehiculo}</td><td>{vehicle.marca || "-"}</td><td>{vehicle.modelo || "-"}</td><td>{vehicle.color || "-"}</td><td><button className="text-button danger-button" type="button" onClick={() => deleteVehicle(vehicle.id)}>Eliminar</button></td></tr>
              ))} empty="Todavía no tienes vehículos registrados." />
            </Panel>
          )}

          {(!section || section === "reservas") && (
            <Panel title="Mis reservas" subtitle="Reservas registradas en tu cuenta.">
              <form className="form-grid" onSubmit={createReservation}>
                <label>Vehículo
                  <select value={reservationVehicleId} onChange={(event) => setReservationVehicleId(event.target.value)} required>
                    <option value="">Selecciona un vehículo</option>
                    {state.vehicles.map((vehicle) => <option key={vehicle.id} value={vehicle.id}>{vehicle.placa}</option>)}
                  </select>
                </label>
                <label>Espacio
                  <select value={reservationSpaceId} onChange={(event) => setReservationSpaceId(event.target.value)} required>
                    <option value="">Selecciona un espacio</option>
                    {state.spaces.map((space) => <option key={space.id} value={space.id}>{space.codigo} - {space.zona || "Zona"}</option>)}
                  </select>
                </label>
                <label>Inicio<input type="datetime-local" value={reservationStart} onChange={(event) => setReservationStart(event.target.value)} required /></label>
                <label>Fin<input type="datetime-local" value={reservationEnd} onChange={(event) => setReservationEnd(event.target.value)} required /></label>
                <div className="form-actions"><button className="primary-button" type="submit">Agregar reserva</button></div>
              </form>
              <Table columns={["Código", "Vehículo", "Espacio", "Inicio", "Fin", "Estado", "Acciones"]} rows={state.reservations.map((reservation) => (
                <tr key={reservation.id}><td>{reservation.codigo}</td><td>{reservation.vehiculo?.placa}</td><td>{reservation.espacio?.codigo}</td><td>{reservation.horaInicio}</td><td>{reservation.horaFinEstimada}</td><td>{reservation.estado}</td><td><button className="text-button danger-button" type="button" onClick={() => deleteReservation(reservation.id)}>Eliminar</button></td></tr>
              ))} empty="No tienes reservas registradas." />
            </Panel>
          )}

          {(!section || section === "estancias") && (
            <Panel title="Mis estancias" subtitle="Ingresos asociados a tus vehículos">
              <Table columns={["Placa", "Vehículo", "Ingreso", "Salida", "Espacio", "Estado"]} rows={(dashboard.movimientos || []).map((movement) => (
                <tr key={movement.id}><td><strong>{movement.placa}</strong></td><td>{movement.tipoVehiculo}</td><td>{movement.ingreso}</td><td>{movement.salida || "-"}</td><td>{movement.puestoCodigo}</td><td>{movement.estado}</td></tr>
              ))} empty="Todavía no tienes estancias registradas." />
            </Panel>
          )}

          {(!section || section === "pagos") && (
            <Panel title="Mis pagos" subtitle="Cobros vinculados a tus reservas">
              <Table columns={["Referencia", "Reserva", "Método", "Valor", "Fecha", "Estado"]} rows={(dashboard.pagos || []).map((payment) => (
                <tr key={payment.id}><td>{payment.referencia}</td><td>{payment.reserva}</td><td>{payment.metodo}</td><td>{payment.valor}</td><td>{payment.fecha}</td><td>{payment.estado}</td></tr>
              ))} empty="Aún no tienes pagos registrados." />
            </Panel>
          )}
        </>
      )}
    </PanelLayout>
  );
}
