import React, { useEffect, useRef, useState } from "react";
import { api } from "../api";
import PanelLayout from "../components/PanelLayout.jsx";
import { Loading, Notice, Panel } from "../components/UI.jsx";

export default function VehicleLocationPage() {
  const [placa, setPlaca] = useState("");
  const [vehicle, setVehicle] = useState(null);
  const [error, setError] = useState("");
  const [loading, setLoading] = useState(false);
  const [searchedPlaca, setSearchedPlaca] = useState("");
  const searchRef = useRef(null);

  useEffect(() => {
    if (!searchedPlaca) return undefined;
    const controller = new AbortController();
    setLoading(true);
    setError("");
    setVehicle(null);
    api.admin.locateVehicle(searchedPlaca, controller.signal)
      .then((result) => setVehicle(result))
      .catch((exception) => {
        if (exception.name !== "AbortError") setError(exception.message);
      })
      .finally(() => {
        if (!controller.signal.aborted) setLoading(false);
      });
    return () => controller.abort();
  }, [searchedPlaca]);

  function search(event) {
    event.preventDefault();
    setSearchedPlaca(placa.trim());
  }

  return (
    <PanelLayout title="Ubicación de Vehículos" eyebrow="Búsqueda" description="Encuentra rápidamente la ubicación registrada.">
      <Notice type="error">{error}</Notice>
      <Panel title="Buscar por placa" subtitle="Solo se muestran vehículos con ingreso activo.">
        <form className="search-row" onSubmit={search}><input ref={searchRef} type="search" value={placa} onChange={(event) => setPlaca(event.target.value)} placeholder="Ej. ABC123" required /><button className="primary-button" type="submit">Buscar vehículo</button></form>
      </Panel>
      {loading && <Loading />}
      {!loading && searchedPlaca && !error && !vehicle && <p className="empty-state panel">No hay un ingreso activo para esa placa.</p>}
      {!searchedPlaca && !loading && <p className="empty-state panel">Ingresa una placa para consultar su ubicación.</p>}
      {vehicle && <section className="vehicle-result"><div className="vehicle-map"><span className="map-label">Nivel {vehicle.nivel || "-"}</span><span className="map-road"></span><span className="map-car">{vehicle.placa}<small>{vehicle.zona || "Zona"}</small></span></div><div className="vehicle-info"><span className="eyebrow">Ingreso activo</span><h2>{vehicle.placa}</h2><p>La ubicación está registrada en el puesto asociado.</p><div className="location-code"><span>Puesto</span><strong>{vehicle.puestoCodigo}</strong></div></div></section>}
    </PanelLayout>
  );
}
