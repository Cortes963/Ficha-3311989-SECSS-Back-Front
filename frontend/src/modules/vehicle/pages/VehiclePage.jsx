import { useCallback, useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { useAuth } from '@/modules/auth/context/AuthContext';
import { DataTable } from '@/components/ui/DataTable';
import {
  ETIQUETA_TIPO,
  actualizarEstadoVehiculo,
  identificadorVehiculo,
  listarMisVehiculos
} from '@/modules/vehicle/services/vehicleService';

const estaActivo = (estado) => Number(estado) === 1 || estado === true;
const cupoActivo = (estado) => estado === 1 || estado === true || String(estado).toLowerCase() === 'activo';

/**
 * Listado "Mis vehículos": punto de entrada del módulo.
 * Desde acá se navega a registrar (/vehiculos/nuevo), consultar
 * (/vehiculos/:id) y editar (/vehiculos/:id/editar).
 */
export const VehiclePage = () => {
  const { hasRole } = useAuth();
  const puedeGestionar = hasRole(['APRENDIZ']);

  const [vehiculos, setVehiculos] = useState([]);
  const [cargando, setCargando] = useState(true);
  const [mensaje, setMensaje] = useState(null);

  // Nota: no se llama setState de forma síncrona acá para que el efecto de
  // carga inicial no dispare renders en cascada (regla react-hooks).
  const cargar = useCallback(() => listarMisVehiculos()
    .then(setVehiculos)
    .catch((error) => setMensaje({ tipo: 'danger', texto: error.message }))
    .finally(() => setCargando(false)), []);

  useEffect(() => { cargar(); }, [cargar]);

  const cambiarEstado = async (vehiculo) => {
    const estado = estaActivo(vehiculo.estado) ? 0 : 1;
    try {
      const respuesta = await actualizarEstadoVehiculo(vehiculo.id, estado);
      setVehiculos((actuales) => actuales.map((item) => item.id === vehiculo.id ? { ...item, estado } : item));
      setMensaje({ tipo: 'success', texto: respuesta?.mensaje || (estado ? 'Vehículo activado.' : 'Vehículo desactivado.') });
    } catch (error) {
      setMensaje({ tipo: 'danger', texto: error.message });
    }
  };

  const columnas = [
    {
      key: 'tipo_vehiculo',
      label: 'Tipo',
      render: (fila) => (
        <span className="badge text-bg-light border">
          <i className={`bi ${fila.tipo_vehiculo === 'MOTO' ? 'bi-scooter' : 'bi-bicycle'} me-1`}></i>
          {ETIQUETA_TIPO[fila.tipo_vehiculo]}
        </span>
      )
    },
    { key: 'identificador', label: 'Placa / N.° marco', render: (fila) => identificadorVehiculo(fila) },
    { key: 'marca', label: 'Marca', render: (fila) => fila.marca || '—' },
    { key: 'color', label: 'Color', render: (fila) => fila.color || '—' },
    {
      key: 'detalle',
      label: 'Detalle',
      render: (fila) => fila.tipo_vehiculo === 'MOTO'
        ? `${fila.detalles.cilindraje || '—'} c.c. · Modelo ${fila.detalles.modelo || '—'}`
        : fila.detalles.clase_bicicleta || '—'
    },
    {
      key: 'estado',
      label: 'Vehículo',
      render: (fila) => (
        <span className={`badge ${estaActivo(fila.estado) ? 'text-bg-success' : 'text-bg-secondary'}`}>
          {estaActivo(fila.estado) ? 'Activo' : 'Inactivo'}
        </span>
      )
    },
    {
      key: 'presencia',
      label: 'Ubicación',
      render: (fila) => (
        <span className={`badge ${fila.esta_adentro ? 'text-bg-warning' : 'text-bg-light border'}`}>
          {fila.esta_adentro ? 'Dentro del establecimiento' : 'Fuera del establecimiento'}
        </span>
      )
    },
    {
      key: 'estado_cupo',
      label: 'Cupo',
      render: (fila) => (
        <span className={`badge ${cupoActivo(fila.estado_cupo) ? 'text-bg-success' : 'text-bg-secondary'}`}>
          {cupoActivo(fila.estado_cupo) ? 'Activo' : (fila.estado_cupo || 'Sin asignar')}
        </span>
      )
    },
    {
      key: 'acciones',
      label: 'Acciones',
      render: (fila) => (
        <div className="d-flex gap-2">
          <Link className="btn btn-sm btn-outline-secondary" to={`/vehiculos/${fila.id}`}>
            <i className="bi bi-eye me-1"></i>Consultar
          </Link>
          {puedeGestionar && (
            <>
              {fila.esta_adentro
                ? <span className="badge text-bg-warning align-self-center">Edición bloqueada mientras esté dentro</span>
                : <Link className="btn btn-sm btn-outline-primary" to={`/vehiculos/${fila.id}/editar`}>
                  <i className="bi bi-pencil me-1"></i>Editar
                </Link>}
              <button className={`btn btn-sm ${estaActivo(fila.estado) ? 'btn-outline-danger' : 'btn-outline-success'}`} type="button" onClick={() => cambiarEstado(fila)}>
                <i className={`bi ${estaActivo(fila.estado) ? 'bi-pause-circle' : 'bi-play-circle'} me-1`}></i>{estaActivo(fila.estado) ? 'Desactivar' : 'Activar'}
              </button>
            </>
          )}
        </div>
      )
    }
  ];

  const acciones = puedeGestionar
    ? <Link className="btn btn-primary" to="/vehiculos/nuevo"><i className="bi bi-plus-lg me-1"></i>Registrar vehículo</Link>
    : null;

  return (
    <section>
      {mensaje && (
        <div className={`alert alert-${mensaje.tipo} alert-dismissible`} role="alert">
          {mensaje.texto}
          <button type="button" className="btn-close" onClick={() => setMensaje(null)} aria-label="Cerrar"></button>
        </div>
      )}
      <DataTable
        title="Mis vehículos"
        columns={columnas}
        rows={vehiculos.map((vehiculo) => ({ ...vehiculo, identificador: identificadorVehiculo(vehiculo) }))}
        loading={cargando}
        actions={acciones}
        empty="Aún no tiene vehículos matriculados. Use «Registrar vehículo» para crear el primero."
      />
    </section>
  );
};
