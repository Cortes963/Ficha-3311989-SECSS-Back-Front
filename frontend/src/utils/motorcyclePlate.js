// Placa estándar de motocicleta: 3 letras + 2 dígitos; algunas series
// autorizadas llevan una letra adicional al final.
export const MOTORCYCLE_PLATE_PATTERN = /^[A-Z]{3}\d{2}[A-Z]?$/;
export const MOTORCYCLE_PLATE_HTML_PATTERN = '[A-Za-z]{3}[0-9]{2}[A-Za-z]?';
export const MOTORCYCLE_PLATE_FORMAT_MESSAGE =
  'Formato inválido: tres letras, dos dígitos y, si la serie lo requiere, una letra final (ABC12 o ABC12D).';

export const normalizeMotorcyclePlate = (value) => String(value ?? '').trim().toUpperCase();

export const isValidMotorcyclePlate = (value) =>
  MOTORCYCLE_PLATE_PATTERN.test(normalizeMotorcyclePlate(value));
