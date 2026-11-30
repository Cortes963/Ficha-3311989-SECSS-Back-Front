/**
 * Backend module: lib.js
 * HTTP handlers and infrastructure for this resource.
 * Validates input, executes database work, and returns API responses.
 */

export const ROLES = Object.freeze({ ADMIN: 'ADMINISTRADOR', JEFE: 'JEFE_SEGURIDAD', CELADOR: 'CELADOR', APRENDIZ: 'APRENDIZ', INVITADO: 'INVITADO' });
export const PQRS = Object.freeze({ RADICADO: 1, EN_TRAMITE: 2, RESUELTO: 3, CERRADO: 4 });
export const EDIT_WINDOW_MINUTES = Number(process.env.EDIT_WINDOW_MINUTES || 5);

export function assertEditableWithinWindow(value, resource) {
  const createdAt = new Date(value);
  if (Number.isNaN(createdAt.getTime())) {
    throw Object.assign(new Error(`No se puede validar la fecha de ${resource}.`), { status: 500 });
  }
  if (Date.now() - createdAt.getTime() > EDIT_WINDOW_MINUTES * 60 * 1000) {
    throw Object.assign(new Error(`${resource} solo puede editarse durante los primeros ${EDIT_WINDOW_MINUTES} minutos.`), { status: 409 });
  }
}

export function integer(value, name) {
  const parsed = Number(value);
  if (!Number.isInteger(parsed) || parsed < 1) throw Object.assign(new Error(`${name} debe ser un entero positivo.`), { status: 400 });
  return parsed;
}
export function page(query) {
  const pagina = query.pagina === undefined ? 1 : integer(query.pagina, 'pagina');
  const limite = query.limite === undefined ? 20 : integer(query.limite, 'limite');
  if (limite > 100) throw Object.assign(new Error('limite no puede superar 100.'), { status: 400 });
  return { pagina, limite, offset: (pagina - 1) * limite };
}
export function required(body, fields) {
  const value = body ?? {};
  for (const field of fields) if (value[field] === undefined || value[field] === null || value[field] === '') throw Object.assign(new Error(`Falta el campo obligatorio: ${field}.`), { status: 400 });
}
export function validateMotorcycleSpecifications(payload) {
  const result = {};
  const currentYear = new Date().getFullYear();
  for (const [field, label, min, max] of [
    ['cilindraje', 'cilindraje', 50, 2000],
    ['modelo', 'modelo', 1970, currentYear + 1]
  ]) {
    if (payload[field] === undefined) continue;
    const raw = payload[field];
    const value = typeof raw === 'number' ? raw
      : typeof raw === 'string' && raw.trim() ? Number(raw) : Number.NaN;
    if (!Number.isInteger(value) || value < min || value > max) {
      const range = field === 'modelo'
        ? `un año entero entre ${min} y ${max}`
        : `un entero entre ${min} y ${max}`;
      throw Object.assign(new Error(`${label} debe ser ${range}.`), { status: 400 });
    }
    result[field] = value;
  }
  return result;
}
export function validateBicycleClass(value) {
  const allowed = ['Montaña', 'Ruta', 'Urbana', 'Electrica'];
  if (typeof value !== 'string' || !allowed.includes(value)) {
    throw Object.assign(new Error(`clase_bicicleta debe ser una de: ${allowed.join(', ')}.`), { status: 400 });
  }
  return value;
}
export function validatePassword(value) {
  if (typeof value !== 'string' || value.length < 8 || !/[A-Z]/.test(value) || !/\d/.test(value) || !/[^A-Za-z0-9]/.test(value)) {
    throw Object.assign(new Error('La contraseña debe tener al menos 8 caracteres, una mayúscula, un número y un símbolo.'), { status: 400 });
  }
}
export function error(res, err) {
  if (err?.code === 'ER_DUP_ENTRY') return res.status(409).json({ ok: false, mensaje: 'El registro ya existe.' });
  if (err?.code === 'ER_NO_REFERENCED_ROW_2') return res.status(400).json({ ok: false, mensaje: 'Una referencia indicada no existe.' });
  console.error(err);
  return res.status(err?.status || 500).json({ ok: false, mensaje: err?.status ? err.message : 'Error interno del servidor.' });
}
export const actorId = (req) => integer(req.user.id, 'usuario del token');
