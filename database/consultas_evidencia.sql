USE miparqueo_db;

-- Usuarios
SELECT * FROM usuarios;

-- Parqueaderos
SELECT * FROM parqueaderos;

-- Puestos / espacios
SELECT * FROM espacios;

-- Vehículos (DELETE en la API usa desactivación lógica: activo = 0)
SELECT * FROM vehiculos;

-- Reservas
SELECT * FROM reservas;

-- Movimientos
SELECT * FROM ingresos_salidas;

-- Pagos
SELECT * FROM pagos;

-- Ubicaciones de vehículos
SELECT * FROM ubicaciones_vehiculo;

-- Alertas / notificaciones
SELECT * FROM notificaciones;

-- Fidelización
SELECT * FROM fidelizacion;
