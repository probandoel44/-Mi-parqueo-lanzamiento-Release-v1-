import React, { useEffect, useRef, useState } from "react";
import { useNavigate } from "react-router-dom";
import { api } from "../api";
import { useAppState } from "../state/AppState.jsx";

export default function LoginPage() {
  const [mode, setMode] = useState("login");
  const [message, setMessage] = useState("");
  const [error, setError] = useState("");
  const [busy, setBusy] = useState(false);
  const firstRef = useRef(null);
  const navigate = useNavigate();
  const { dispatch } = useAppState();

  useEffect(() => {
    if (window.__miparqueoSessionExpired) {
      setError("La sesión caducó. Inicia sesión nuevamente.");
      window.__miparqueoSessionExpired = false;
    }
    const onSessionExpired = (event) => {
      setError(event.detail || "La sesión caducó. Inicia sesión nuevamente.");
    };
    window.addEventListener("miparqueo:session-expired", onSessionExpired);
    return () => window.removeEventListener("miparqueo:session-expired", onSessionExpired);
  }, []);

  function switchMode(nextMode) {
    setMode(nextMode);
    setError("");
    setMessage("");
  }

  async function submit(event) {
    event.preventDefault();
    setError("");
    setMessage("");
    setBusy(true);
    const form = new FormData(event.currentTarget);
    const payload = {
      usuario: String(form.get("usuario") || "").trim(),
      contrasena: String(form.get("contrasena") || "")
    };
    if (mode === "register") {
      payload.nombres = String(form.get("nombres") || "").trim();
      payload.apellidos = String(form.get("apellidos") || "").trim();
    }
    try {
      const result = mode === "login"
        ? await api.auth.login(payload)
        : await api.auth.register(payload);
      if (mode === "register") {
        setMessage(result.mensaje || "Cuenta creada. Ya puedes iniciar sesión.");
        switchMode("login");
        firstRef.current?.focus();
      } else {
        setMessage(result.mensaje || "Autenticación satisfactoria.");
        dispatch({ type: "session/set", payload: { rol: result.rol } });
        navigate(result.rol === 1 ? "/dashboard" : "/cliente", { replace: true });
      }
    } catch (exception) {
      setError(exception.message);
    } finally {
      setBusy(false);
    }
  }

  return (
    <main className="login-layout">
      <aside className="brand-panel" aria-label="MiParqueo">
        <a className="brand-name" href="#/login">Mi<span className="brand-mark">.</span>Parqueo</a>
        <div className="brand-caption"><p>Acceso seguro</p><h1>MiParqueo</h1></div>
        <div className="brand-footer">Bogotá, Colombia</div>
      </aside>
      <section className="auth-panel">
        <div className="auth-card">
          <p className="eyebrow">Portal de acceso</p>
          <h2>{mode === "login" ? "Inicia sesión" : "Crea tu cuenta"}</h2>
          <p className="intro">{mode === "login" ? "Ingresa con tu correo y contraseña." : "Regístrate con tu nombre, correo y contraseña."}</p>
          <div className="mode-switch" role="tablist" aria-label="Acceso a la cuenta">
            <button type="button" role="tab" aria-selected={mode === "login"} onClick={() => switchMode("login")}>Ingresar</button>
            <button type="button" role="tab" aria-selected={mode === "register"} onClick={() => switchMode("register")}>Crear cuenta</button>
          </div>
          {error && <p className="message" role="alert">{error}</p>}
          {message && <p className="message" data-state="success" role="status">{message}</p>}
          <form onSubmit={submit}>
            {mode === "register" && (
              <>
                <div className="field"><label htmlFor="nombres">Nombre</label><input ref={firstRef} id="nombres" name="nombres" maxLength="80" autoComplete="given-name" required /></div>
                <div className="field"><label htmlFor="apellidos">Apellido</label><input id="apellidos" name="apellidos" maxLength="80" autoComplete="family-name" required /></div>
              </>
            )}
            <div className="field"><label htmlFor="usuario">Correo electrónico</label><input ref={mode === "login" ? firstRef : null} id="usuario" name="usuario" type="email" autoComplete="username" required /></div>
            <div className="field"><label htmlFor="contrasena">Contraseña</label><input id="contrasena" name="contrasena" type="password" autoComplete={mode === "login" ? "current-password" : "new-password"} required /></div>
            <button className="submit-button" type="submit" disabled={busy}>{busy ? "Procesando..." : mode === "login" ? "Iniciar sesión" : "Crear cuenta"}</button>
          </form>
        </div>
      </section>
    </main>
  );
}
