/**
 * Backend module: lib.js
 * HTTP handlers and infrastructure for this resource.
 * Validates input, executes database work, and returns API responses.
 */

export const ROLES = Object.freeze({ ADMIN: 'ADMINISTRADOR', JEFE: 'JEFE_SEGURIDAD', CELADOR: 'CELADOR', APRENDIZ: 'APRENDIZ', INVITADO: 'INVITADO' });
export const PQRS = Object.freeze({ RADICADO: 1, EN_TRAMITE: 2, RESUELTO: 3, CERRADO: 4 });
export const EDIT_WINDOW_MINUTES = Number(process.env.EDIT_WINDOW_MINUTES || 5);

const TEXT_PRESERVATION_KEYS = /(password|contrasena|token|cuerpo|descripcion|description|contenido|observacion|comentario|ruta|path|url|archivo|filename|base64|nombre_centro|primer_nombre|segundo_nombre|primer_apellido|segundo_apellido|marca|color|clase_bicicleta|tipoBicicleta)/i;

/** Normaliza textos breves antes de persistirlos sin alterar credenciales ni texto libre extenso. */
export function normalizeTextFields(value, key = '') {
  if (typeof value === 'string') {
    if (TEXT_PRESERVATION_KEYS.test(key) || /^(imagen|image)_/i.test(key)) return value;
    const compact = value.trim().replace(/\s+/gu, ' ');
    return /(correo|email)/i.test(key) ? compact.toLocaleLowerCase('es-CO') : compact.toLocaleUpperCase('es-CO');
  }
  if (Array.isArray(value)) return value.map((item) => normalizeTextFields(item, key));
  if (value && typeof value === 'object') {
    return Object.fromEntries(Object.entries(value).map(([childKey, childValue]) => [
      childKey,
      normalizeTextFields(childValue, childKey)
    ]));
  }
  return value;
}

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
const MOTORCYCLE_PLATE_PATTERN = /^[A-Z]{3}\d{2}[A-Z]?$/;
export function normalizeMotorcyclePlate(value) {
  const plate = String(value ?? '').trim().toUpperCase();
  if (!MOTORCYCLE_PLATE_PATTERN.test(plate)) {
    throw Object.assign(
      new Error('placa debe tener un formato válido: tres letras y dos dígitos, con una letra final solo si la serie lo requiere (ejemplos: ABC12 o ABC12D).'),
      { status: 400 }
    );
  }
  return plate;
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
  if (typeof value !== 'string' || value !== value.trim() || !allowed.includes(value)) {
    throw Object.assign(new Error(`clase_bicicleta debe ser una de: Montaña, Ruta, Urbana, Electrica.`), { status: 400 });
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
