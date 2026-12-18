import type { CompetenciaAltaRequestDTO } from "@/types/competencia";

export interface FactorFormRow {
  uid: string;
  nombre: string;
  descripcion: string;
}

export interface CompetenciaFieldErrors {
  nombre?: string;
  descripcion?: string;
}

export interface FactorRowError {
  nombre?: string;
  descripcion?: string;
}

export interface ValidacionCompetenciaResult {
  valido: boolean;
  fieldErrors: CompetenciaFieldErrors;
  rowErrors: Record<string, FactorRowError>;
  uidsConErrorDescripcion: string[];
}

export const MAX_NOMBRE_COMPETENCIA = 150;
export const MAX_DESCRIPCION_COMPETENCIA = 1000;
export const MAX_NOMBRE_FACTOR = 150;
export const MAX_DESCRIPCION_FACTOR = 1000;

let contadorFactor = 0;

/**
 * Crea un factor vacío con identificador único estable para el renderizado.
 */
export function crearFilaFactor(): FactorFormRow {
  contadorFactor += 1;
  return {
    uid: `comp-factor-${Date.now()}-${contadorFactor}`,
    nombre: "",
    descripcion: "",
  };
}

/**
 * Normaliza el nombre de un factor igual que GestorCompetencia (trim, espacios y minúsculas).
 */
export function normalizarNombreFactor(texto: string): string {
  return texto.trim().replace(/\s+/g, " ").toLowerCase();
}

/**
 * Devuelve los uid de los factores que comparten nombre normalizado no vacío.
 */
export function obtenerUidsFactoresDuplicados(
  factores: FactorFormRow[]
): Set<string> {
  const grupos = new Map<string, string[]>();
  for (const factor of factores) {
    const clave = normalizarNombreFactor(factor.nombre);
    if (!clave) continue;
    const lista = grupos.get(clave);
    if (lista) {
      lista.push(factor.uid);
    } else {
      grupos.set(clave, [factor.uid]);
    }
  }

  const duplicados = new Set<string>();
  for (const uids of grupos.values()) {
    if (uids.length > 1) {
      for (const uid of uids) duplicados.add(uid);
    }
  }
  return duplicados;
}

/**
 * Serializa el estado editable del formulario para detectar cambios sin guardar.
 */
export function serializarEstadoCompetencia(
  nombre: string,
  descripcion: string,
  factores: FactorFormRow[]
): string {
  return JSON.stringify({
    nombre,
    descripcion,
    factores: factores.map((f) => ({
      nombre: f.nombre,
      descripcion: f.descripcion,
    })),
  });
}

/**
 * Valida todos los campos de la competencia y de sus factores de forma simultánea.
 */
export function validarFormularioCompetencia(
  nombre: string,
  descripcion: string,
  factores: FactorFormRow[]
): ValidacionCompetenciaResult {
  const fieldErrors: CompetenciaFieldErrors = {};
  const rowErrors: Record<string, FactorRowError> = {};
  const uidsConErrorDescripcion: string[] = [];

  const nombreLimpio = nombre.trim();
  if (!nombreLimpio) {
    fieldErrors.nombre = "Debe ingresar el nombre de la competencia.";
  } else if (nombreLimpio.length > MAX_NOMBRE_COMPETENCIA) {
    fieldErrors.nombre = `El nombre no puede superar los ${MAX_NOMBRE_COMPETENCIA} caracteres.`;
  }

  const descLimpia = descripcion.trim();
  if (!descLimpia) {
    fieldErrors.descripcion = "Debe ingresar la descripción de la competencia.";
  } else if (descLimpia.length > MAX_DESCRIPCION_COMPETENCIA) {
    fieldErrors.descripcion = `La descripción no puede superar los ${MAX_DESCRIPCION_COMPETENCIA} caracteres.`;
  }

  const duplicados = obtenerUidsFactoresDuplicados(factores);
  for (const factor of factores) {
    const err: FactorRowError = {};
    const fNombre = factor.nombre.trim();
    if (!fNombre) {
      err.nombre = "Debe ingresar el nombre del factor.";
    } else if (fNombre.length > MAX_NOMBRE_FACTOR) {
      err.nombre = `El nombre del factor no puede superar los ${MAX_NOMBRE_FACTOR} caracteres.`;
    } else if (duplicados.has(factor.uid)) {
      err.nombre = "Nombre de factor repetido.";
    }

    const fDesc = factor.descripcion.trim();
    if (!fDesc) {
      err.descripcion = "Debe ingresar la descripción del factor.";
      uidsConErrorDescripcion.push(factor.uid);
    } else if (fDesc.length > MAX_DESCRIPCION_FACTOR) {
      err.descripcion = `La descripción no puede superar los ${MAX_DESCRIPCION_FACTOR} caracteres.`;
      uidsConErrorDescripcion.push(factor.uid);
    }

    if (err.nombre || err.descripcion) {
      rowErrors[factor.uid] = err;
    }
  }

  const valido =
    Object.keys(fieldErrors).length === 0 &&
    Object.keys(rowErrors).length === 0;

  return { valido, fieldErrors, rowErrors, uidsConErrorDescripcion };
}

/**
 * Construye el payload esperado por POST /competencias preservando el orden visual.
 */
export function construirCompetenciaAltaDTO(
  nombre: string,
  descripcion: string,
  factores: FactorFormRow[]
): CompetenciaAltaRequestDTO {
  return {
    nombre: nombre.trim().replace(/\s+/g, " "),
    descripcion: descripcion.trim(),
    factores: factores.map((f) => ({
      nombre: f.nombre.trim().replace(/\s+/g, " "),
      descripcion: f.descripcion.trim(),
    })),
  };
}
