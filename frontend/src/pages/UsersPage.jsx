import React, { useEffect, useState } from "react";
import { useNavigate, useParams } from "react-router-dom";
import { api } from "../api";
import PanelLayout from "../components/PanelLayout.jsx";
import { Loading, Notice, Panel, Table } from "../components/UI.jsx";

export default function UsersPage({ mode }) {
  const { id } = useParams();
  const navigate = useNavigate();
  const [users, setUsers] = useState([]);
  const [error, setError] = useState("");
  const [loading, setLoading] = useState(true);
  const [form, setForm] = useState({ nombre: "", apellido: "", correo: "", telefono: "", contrasena: "" });

  useEffect(() => {
    const controller = new AbortController();
    async function load() {
      try {
        if (mode === "form") {
          if (id) {
            const user = await api.admin.users.get(Number(id));
            setForm({ nombre: user.nombre || "", apellido: user.apellido || "", correo: user.correo || "", telefono: user.telefono || "", contrasena: "" });
          }
        } else {
          setUsers(await api.admin.users.list());
        }
      } catch (exception) { setError(exception.message); }
      finally { if (!controller.signal.aborted) setLoading(false); }
    }
    load();
    return () => controller.abort();
  }, [id, mode]);

  async function save(event) {
    event.preventDefault();
    const payload = { nombre: form.nombre, apellido: form.apellido, correo: form.correo, telefono: form.telefono };
    if (form.contrasena) payload.contrasena = form.contrasena;
    try {
      if (id) await api.admin.users.update(Number(id), payload);
      else await api.admin.users.create(payload);
      navigate("/usuarios");
    } catch (exception) { setError(exception.message); }
  }

  async function deactivate(userId) { try { await api.admin.users.deactivate(userId); setUsers((current) => current.map((user) => user.id_usuario === userId ? { ...user, estado: "inactivo" } : user)); } catch (exception) { setError(exception.message); } }
  async function deletePhysical(userId) { if (!window.confirm("¿Eliminar permanentemente esta cuenta y sus registros asociados?")) return; try { await api.admin.users.deletePhysical(userId); setUsers((current) => current.filter((user) => user.id_usuario !== userId)); } catch (exception) { setError(exception.message); } }

  if (mode === "form") {
    return (
      <PanelLayout title={id ? "Editar usuario" : "Nuevo usuario"} eyebrow="Administración" description="El correo será el usuario de ingreso. Las contraseñas se guardan cifradas.">
        <Notice type="error">{error}</Notice>
        <Panel title={id ? "Editar usuario" : "Nuevo usuario"}><form className="form-grid" onSubmit={save}><label>Nombres<input value={form.nombre} onChange={(event) => setForm({ ...form, nombre: event.target.value })} required maxLength="80" /></label><label>Apellidos<input value={form.apellido} onChange={(event) => setForm({ ...form, apellido: event.target.value })} required maxLength="80" /></label><label className="full-field">Correo de ingreso<input type="email" value={form.correo} onChange={(event) => setForm({ ...form, correo: event.target.value })} required maxLength="120" /></label><label>Teléfono<input value={form.telefono} onChange={(event) => setForm({ ...form, telefono: event.target.value })} required maxLength="15" /></label><label>Contraseña<input type="password" value={form.contrasena} onChange={(event) => setForm({ ...form, contrasena: event.target.value })} placeholder={id ? "Déjala vacía para conservar" : ""} required={!id} /></label><div className="form-actions"><button className="outline-button" type="button" onClick={() => navigate("/usuarios")}>Cancelar</button><button className="primary-button" type="submit">Guardar usuario</button></div></form></Panel>
      </PanelLayout>
    );
  }

  const rows = users.map((user) => <tr key={user.id_usuario || user.id}><td><strong>{user.nombre} {user.apellido}</strong><small>{user.correo}</small></td><td>{user.telefono}</td><td>{user.estado}</td><td>{user.puntos ?? 0} pts · {user.visitas ?? 0} visitas</td><td><button className="text-button" type="button" onClick={() => navigate(`/usuarios/${user.id_usuario || user.id}`)}>Editar</button>{user.estado === "activo" && <button className="text-button" type="button" onClick={() => deactivate(user.id_usuario || user.id)}>Desactivar</button>}<button className="text-button danger-button" type="button" onClick={() => deletePhysical(user.id_usuario || user.id)}>Eliminar</button></td></tr>);
  return (
    <PanelLayout title="Usuarios" eyebrow="Administración" description="Administra las cuentas de administradores, operadores y clientes.">
      <Notice type="error">{error}</Notice>{loading ? <Loading /> : <><button className="primary-button" type="button" onClick={() => navigate("/usuarios/nuevo")}>Nuevo usuario</button><Panel title="Cuentas"><Table columns={["Usuario", "Teléfono", "Estado", "Actividad", "Acciones"]} rows={rows} /></Panel></>}
    </PanelLayout>
  );
}
