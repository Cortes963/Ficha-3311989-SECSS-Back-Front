import { useEffect, useState } from 'react';
import { apiClient } from '@/services/apiClient';
import { DataTable } from '@/components/ui/DataTable';
import { useAuth } from '@/modules/auth/context/AuthContext';
import { Link } from 'react-router-dom';
import { useNavigate } from 'react-router-dom';

export const EntriesPage = () => {
  const { user } = useAuth();
  const navigate = useNavigate();
  const [rows, setRows] = useState([]);
  const [error, setError] = useState('');
  useEffect(() => {
    const privateView = user?.roles?.some((role) => ['APRENDIZ', 'INVITADO'].includes(role));
    apiClient.get(privateView ? '/input_output/me?limite=100' : '/input_output?limite=100')
      .then((response) => setRows(response.datos || []))
      .catch((e) => setError(e.message));
  }, [user?.roles]);

  const formatDate = (value) => {
  if (!value) return '—';
  const date = new Date(value);
  if (Number.isNaN(date.getTime())) return value;
  return date.toLocaleString('es-CO', {
    year: 'numeric',
    month: '2-digit',
    day: '2-digit',
    hour: '2-digit',
    minute: '2-digit',
    hour12: true
  });
};
   return <>
    <DataTable
      title="Entradas y Salidas"
      columns={[
        { key: 'tipo_vehiculo', label: 'Tipo de vehículo' },
        { key: 'marca', label: 'Marca' },
        { key: 'identificador_vehiculo', label: 'Placa / Marco' },
        { key: 'persona_ingresa', label: 'Persona que ingresa' },
        { key: 'documento_persona', label: 'Documento' },
        { key: 'fecha_hora_ingreso', label: 'Fecha ingreso', render: (row) => formatDate(row.fecha_hora_ingreso) },
        { key: 'fecha_hora_salida', label: 'Fecha salida', render: (row) => formatDate(row.fecha_hora_salida) },
        { key: 'estado_movimiento', label: 'Estado', filterValue: (row) => row.fecha_hora_salida ? 'Fuera' : 'Dentro', filterOptions: ['Dentro', 'Fuera'], render: (row) => row.fecha_hora_salida ? 'Fuera' : 'Dentro' },
        { key: 'celador_ingreso', label: 'Celador de ingreso' },
        { key: 'celador_salida', label: 'Celador de salida' },
        { key: 'actions', label: 'Acciones', filterable: false, sortable: false, render: (row) => <Link className="btn btn-sm btn-outline-primary" to={`/entradas-salidas/${row.registro_id || row.id}`}>Consultar</Link> }
      ]}
      rows={rows}
      actions={user?.roles?.includes('CELADOR') && <div className="d-flex gap-2"><button className="btn btn-primary" onClick={() => navigate('/entradas-salidas/operar')}>Registrar operación</button><button className="btn btn-outline-primary" onClick={() => navigate('/entradas-salidas/invitado/nuevo')}>Registrar invitado</button></div>}
    />
        <div className="small text-danger mt-2">{error}</div>
  </>;
};
