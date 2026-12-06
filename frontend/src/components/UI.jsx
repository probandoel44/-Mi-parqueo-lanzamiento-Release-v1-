import React from "react";

export function Notice({ type = "success", children }) {
  if (!children) return null;
  return <p className={`notice notice--${type}`} role={type === "error" ? "alert" : "status"}>{children}</p>;
}

export function Loading({ children = "Cargando..." }) {
  return <div className="loading-state" role="status">{children}</div>;
}

export function EmptyState({ children }) {
  return <p className="empty-state panel">{children}</p>;
}

export function Panel({ title, subtitle, children, headingAction, id }) {
  return (
    <section className="panel" id={id}>
      {(title || subtitle || headingAction) && (
        <div className="panel-heading">
          <div>{title && <h2>{title}</h2>}{subtitle && <span className="muted">{subtitle}</span>}</div>
          {headingAction}
        </div>
      )}
      {children}
    </section>
  );
}

export function StatCard({ label, value, small, accent = false }) {
  return <article className={`stat-card${accent ? " accent" : ""}`}><span>{label}</span><strong>{value}</strong>{small && <small>{small}</small>}</article>;
}

export function Table({ columns, rows, empty = "No hay registros." }) {
  return (
    <div className="table-wrap">
      <table>
        <thead><tr>{columns.map((column) => <th key={column}>{column}</th>)}</tr></thead>
        <tbody>
          {rows.length === 0
            ? <tr><td className="empty-state" colSpan={columns.length}>{empty}</td></tr>
            : rows}
        </tbody>
      </table>
    </div>
  );
}

export function PrimaryButton({ children, ...props }) {
  return <button className="primary-button" {...props}>{children}</button>;
}

export function OutlineButton({ children, ...props }) {
  return <button className="outline-button" {...props}>{children}</button>;
}

export function TextButton({ children, ...props }) {
  return <button className="text-button" {...props}>{children}</button>;
}
