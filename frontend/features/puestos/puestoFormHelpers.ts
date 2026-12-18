import type { PuestoAltaRequestDTO } from "@/types/puesto";

export interface CompetenciaPuestoRow {
  uid: string;
  competenciaId: string;
  puntajeMinimo: string;
}

export interface PuestoFieldErrors {
  empresaId?: string;
  nombre?: string;
  descripcion?: string;
}

export interface PuestoRowError {
  competenciaId?: string;
  puntajeMinimo?: string;
}

export interface ValidacionPuestoResult {
  valido: boolean;
  fieldErrors: PuestoFieldErrors;
  rowErrors: Record<string, PuestoRowError>;
}

export const MAX_NOMBRE_PUESTO = 150;
export const MAX_DESCRIPCION_PUESTO = 1000;

let contadorFila = 0;

/**
 * Crea una fila vacía de competencia requerida con identificador único de render.
 */
export function crearFilaCompetencia(): CompetenciaPuestoRow {
  contadorFila += 1;
  return {
    uid: `puesto-comp-${Date.now()}-${contadorFila}`,
    competenciaId: "",
    puntajeMinimo: "",
  };
}

/**
 * Serializa el estado editable del formulario para detectar cambios sin guardar.
 */
export function serializarEstadoPuesto(
  empresaId: string,
  nombre: string,
  descripcion: string,
  filas: CompetenciaPuestoRow[]
): string {
  return JSON.stringify({
    empresaId,
    nombre,
    descripcion,
    filas: filas.map((f) => ({
      competenciaId: f.competenciaId,
      puntajeMinimo: f.puntajeMinimo,
    })),
  });
}

function esPuntajeValido(valor: string): boolean {
  const limpio = valor.trim();
  if (!/^\d+$/.test(limpio)) return false;
  const numero = Number(limpio);
  return Number.isInteger(numero) && numero >= 0 && numero <= 10;
}

/**
 * Valida todos los campos del formulario de alta de puesto de forma simultánea.
 */
export function validarFormularioPuesto(
  empresaId: string,
  nombre: string,
  descripcion: string,
  filas: CompetenciaPuestoRow[]
): ValidacionPuestoResult {
  const fieldErrors: PuestoFieldErrors = {};
  const rowErrors: Record<string, PuestoRowError> = {};

  const empresaNum = Number(empresaId);
  if (!empresaId || !Number.isInteger(empresaNum) || empresaNum <= 0) {
    fieldErrors.empresaId = "Debe seleccionar una empresa.";
  }

  const nombreLimpio = nombre.trim();
  if (!nombreLimpio) {
    fieldErrors.nombre = "Debe ingresar el nombre del puesto.";
  } else if (nombreLimpio.length > MAX_NOMBRE_PUESTO) {
    fieldErrors.nombre = `El nombre del puesto no puede superar los ${MAX_NOMBRE_PUESTO} caracteres.`;
  }

  const descLimpia = descripcion.trim();
  if (!descLimpia) {
    fieldErrors.descripcion = "Debe ingresar la descripción del puesto.";
  } else if (descLimpia.length > MAX_DESCRIPCION_PUESTO) {
    fieldErrors.descripcion = `La descripción del puesto no puede superar los ${MAX_DESCRIPCION_PUESTO} caracteres.`;
  }

  const seleccionadas = new Set<string>();
  for (const fila of filas) {
    const err: PuestoRowError = {};
    if (!fila.competenciaId) {
      err.competenciaId = "Seleccione una competencia.";
    } else if (seleccionadas.has(fila.competenciaId)) {
      err.competenciaId = "Esta competencia ya fue agregada.";
    } else {
      seleccionadas.add(fila.competenciaId);
    }

    if (!fila.puntajeMinimo.trim()) {
      err.puntajeMinimo = "Ingrese un puntaje (0 a 10).";
    } else if (!esPuntajeValido(fila.puntajeMinimo)) {
      err.puntajeMinimo = "Debe ser un entero entre 0 y 10.";
    }

    if (err.competenciaId || err.puntajeMinimo) {
      rowErrors[fila.uid] = err;
    }
  }

  const valido =
    Object.keys(fieldErrors).length === 0 &&
    Object.keys(rowErrors).length === 0;

  return { valido, fieldErrors, rowErrors };
}

/**
 * Construye el payload esperado por POST /puestos a partir de un estado válido.
 */
export function construirPuestoAltaDTO(
  empresaId: string,
  nombre: string,
  descripcion: string,
  filas: CompetenciaPuestoRow[]
): PuestoAltaRequestDTO {
  return {
    empresaId: Number(empresaId),
    nombre: nombre.trim().replace(/\s+/g, " "),
    descripcion: descripcion.trim(),
    competencias: filas.map((f) => ({
      competenciaId: Number(f.competenciaId),
      puntajeMinimo: Number(f.puntajeMinimo.trim()),
    })),
  };
}
