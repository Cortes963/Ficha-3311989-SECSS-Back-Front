import { useMemo, useState } from 'react';
import { Link } from 'react-router-dom';

const asValues = (value) => Array.isArray(value) ? value : [value];
const displayValue = (value) => value == null || value === '' ? '' : String(value);
const optionValue = (option) => typeof option === 'object' ? String(option.value) : String(option);
const optionLabel = (option) => typeof option === 'object' ? option.label : String(option);

export const DataTable = ({ title, columns, rows, searchable = true, loading = false, empty = 'No hay registros para mostrar.', actions }) => {
  const [query, setQuery] = useState('');
  const [filters, setFilters] = useState({});
  const [sort, setSort] = useState({ key: '', direction: 'asc' });
  const [showColumns, setShowColumns] = useState(false);
  const [visibleKeys, setVisibleKeys] = useState(() => new Set(columns.map((column) => column.key)));

  const visibleColumns = columns.filter((column) => visibleKeys.has(column.key));
  const filterColumns = visibleColumns.filter((column) => column.filterable !== false && !['actions', 'action', 'acciones'].includes(column.key.toLowerCase()));

  const getValue = (row, column) => column.filterValue
    ? column.filterValue(row)
    : row[column.filterKey || column.key];

  const filterMeta = useMemo(() => filterColumns.map((column) => {
    if (column.filterOptions) return { column, options: column.filterOptions };
    const values = rows.flatMap((row) => asValues(getValue(row, column)))
      .filter((value) => value != null && value !== '')
      .map((value) => String(value));
    const unique = [...new Set(values)].sort((a, b) => a.localeCompare(b, 'es', { numeric: true, sensitivity: 'base' }));
    return { column, options: unique.length > 0 && unique.length <= 18 ? unique : null };
  }), [filterColumns, rows]);

  const filteredRows = useMemo(() => {
    const text = query.trim().toLocaleLowerCase('es');
    const matching = rows.filter((row) => {
      if (text && !Object.values(row).some((value) => JSON.stringify(value ?? '').toLocaleLowerCase('es').includes(text))) return false;
      return filterMeta.every(({ column }) => {
        const filter = filters[column.key];
        if (filter == null || filter === '') return true;
        const values = asValues(getValue(row, column)).map((value) => displayValue(value).toLocaleLowerCase('es'));
        if (column.filterOptions) return values.includes(String(filter).toLocaleLowerCase('es'));
        const meta = filterMeta.find((item) => item.column.key === column.key);
        return meta?.options ? values.includes(String(filter).toLocaleLowerCase('es')) : values.some((value) => value.includes(String(filter).toLocaleLowerCase('es')));
      });
    });

    if (!sort.key) return matching;
    const column = columns.find((item) => item.key === sort.key);
    const direction = sort.direction === 'asc' ? 1 : -1;
    return [...matching].sort((left, right) => {
      const leftRaw = column?.sortValue ? column.sortValue(left) : getValue(left, column || { key: sort.key });
      const rightRaw = column?.sortValue ? column.sortValue(right) : getValue(right, column || { key: sort.key });
      const leftNum = Number(leftRaw);
      const rightNum = Number(rightRaw);
      let comparison;
      if (leftRaw == null || leftRaw === '') comparison = rightRaw == null || rightRaw === '' ? 0 : -1;
      else if (rightRaw == null || rightRaw === '') comparison = 1;
      else if (Number.isFinite(leftNum) && Number.isFinite(rightNum) && String(leftRaw).trim() !== '' && String(rightRaw).trim() !== '') comparison = leftNum - rightNum;
      else comparison = String(leftRaw).localeCompare(String(rightRaw), 'es', { numeric: true, sensitivity: 'base' });
      return comparison * direction;
    });
  }, [rows, query, filters, filterMeta, sort, columns]);

  const toggleSort = (column) => {
    if (column.sortable === false || ['actions', 'action', 'acciones'].includes(column.key.toLowerCase())) return;
    setSort((current) => ({ key: column.key, direction: current.key === column.key && current.direction === 'asc' ? 'desc' : 'asc' }));
  };
  const resetFilters = () => { setQuery(''); setFilters({}); setSort({ key: '', direction: 'asc' }); };

  return (
    <section className="card border-0 shadow-sm rounded-3 overflow-hidden border-top border-3 border-success">
      <div className="card-header bg-white border-bottom-0 pt-3 px-4 d-flex flex-wrap gap-3 justify-content-between align-items-center">
        <h2 className="h5 mb-0 fw-bold">{title}</h2>
        <div className="d-flex align-items-center gap-2 flex-wrap">
          <span className="small text-secondary">{filteredRows.length} de {rows.length}</span>
          <div className="position-relative">
            <button type="button" className="btn btn-sm btn-outline-secondary" onClick={() => setShowColumns((open) => !open)}><i className="bi bi-layout-three-columns me-1"></i>Columnas</button>
            {showColumns && <div className="position-absolute end-0 bg-white border rounded shadow p-2" style={{ zIndex: 5, minWidth: 190, maxHeight: 320, overflowY: 'auto' }}>
              {columns.map((column) => (
                <label key={column.key} className="d-flex gap-2 align-items-center p-1 small">
                  <input type="checkbox" checked={visibleKeys.has(column.key)} onChange={() => setVisibleKeys((current) => {
                    const next = new Set(current);
                    if (next.has(column.key)) next.delete(column.key); else next.add(column.key);
                    return next;
                  })} />
                  {column.label}
                </label>
              ))}
            </div>}
          </div>
          <button type="button" className="btn btn-sm btn-outline-secondary" onClick={resetFilters}>Limpiar filtros</button>
          <Link to="/" className="btn btn-sm btn-outline-secondary"><i className="bi bi-arrow-left me-1"></i>Volver</Link>
          {actions}
        </div>
      </div>

      {searchable && (
        <div className="px-4 pb-3">
          <div className="position-relative">
            <i className="bi bi-search position-absolute text-secondary" style={{ top: '50%', left: '16px', transform: 'translateY(-50%)' }}></i>
            <input className="form-control rounded-pill ps-5 bg-light border-1" placeholder="Buscar en todas las columnas..." value={query} onChange={(event) => setQuery(event.target.value)} />
          </div>
        </div>
      )}

      <div className="table-responsive">
        <table className="table table-hover align-middle mb-0">
          <thead className="table-light">
            <tr className="border-bottom">
              {visibleColumns.map((column) => (
                <th key={column.key} className="text-secondary fw-semibold py-3 px-4">
                  <button type="button" className="btn btn-link p-0 text-secondary text-decoration-none fw-semibold" onClick={() => toggleSort(column)} title="Ordenar por esta columna">
                    {column.label}{sort.key === column.key && <i className={`bi bi-caret-${sort.direction === 'asc' ? 'up' : 'down'}-fill ms-1`} aria-label={sort.direction === 'asc' ? 'Ascendente' : 'Descendente'} />}
                    {column.sortable !== false && <i className="bi bi-arrow-down-up ms-1 small opacity-50" />}
                  </button>
                </th>
              ))}
            </tr>
            {filterColumns.length > 0 && <tr>
              {visibleColumns.map((column) => {
                const meta = filterMeta.find((item) => item.column.key === column.key);
                if (!meta) return <th key={column.key} className="px-3 py-2"></th>;
                return <th key={column.key} className="px-3 py-2">
                  {meta.options ? <select className="form-select form-select-sm" aria-label={`Filtrar ${column.label}`} value={filters[column.key] || ''} onChange={(event) => setFilters((current) => ({ ...current, [column.key]: event.target.value }))}>
                    <option value="">Todos</option>
                    {meta.options.map((option) => <option key={optionValue(option)} value={optionValue(option)}>{optionLabel(option)}</option>)}
                  </select> : <input className="form-control form-control-sm" aria-label={`Filtrar ${column.label}`} placeholder={`Filtrar ${column.label}`} value={filters[column.key] || ''} onChange={(event) => setFilters((current) => ({ ...current, [column.key]: event.target.value }))} />}
                </th>;
              })}
            </tr>}
          </thead>
          <tbody>
            {loading ? <tr><td colSpan={Math.max(visibleColumns.length, 1)} className="text-center py-5">Cargando...</td></tr>
              : filteredRows.length ? filteredRows.map((row, index) => (
                <tr key={row.id ?? index} className="border-bottom">
                  {visibleColumns.map((column) => <td key={column.key} className="py-3 px-4">{column.render ? column.render(row) : row[column.key] ?? '—'}</td>)}
                </tr>
              )) : <tr><td colSpan={Math.max(visibleColumns.length, 1)} className="text-center text-muted py-5">{empty}</td></tr>}
          </tbody>
        </table>
      </div>
    </section>
  );
};
