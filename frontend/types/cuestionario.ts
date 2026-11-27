/**
 * DTOs y tipos del dominio para el flujo de resolución de cuestionarios del candidato.
 * Alineados 1:1 con los Java records y enums del backend `capital-humano`:
 * - EstadoCuestionario.java
 * - MotivoCierre.java
 * - EstadoSesionCuestionarioDTO.java
 * - InstruccionesCuestionarioDTO.java
 * - ResumenReanudacionDTO.java
 * - BloquePreguntasDTO.java
 * - PreguntaCuestionarioDTO.java
 * - OpcionCuestionarioDTO.java
 * - RespuestaDTO.java
 * - ResultadoEnvioBloqueDTO.java
 * - CuestionarioCerradoDTO.java
 * - CuestionarioFinalizadoDTO.java
 */

export type EstadoCuestionario =
  | "ACTIVO"
  | "EN_PROCESO"
  | "COMPLETO"
  | "INCOMPLETO"
  | "SIN_CONTESTAR";

export type MotivoCierre =
  | "TIEMPO_ACTIVO_VENCIDO"
  | "TIEMPO_EN_PROCESO_VENCIDO"
  | "ACCESOS_AGOTADOS"
  | "CUESTIONARIO_COMPLETADO";

export type TipoEstadoSesion = "CERRADO" | "INSTRUCCIONES" | "REANUDACION";

export interface InstruccionesCuestionarioDTO {
  cuestionarioId: number;
  candidatoNombre: string;
  puestoNombre: string;
  empresaNombre: string;
  tipoDocumento: string;
  nroDocumento: string;
  tiempoMaximoMinutos: number;
  cantMaxAccesos: number;
  totalBloques: number;
  preguntasPorBloque: number;
  totalPreguntas: number;
  instrucciones: string | null;
}

export interface ResumenReanudacionDTO {
  cuestionarioId: number;
  candidatoNombre: string;
  puestoNombre: string;
  empresaNombre: string;
  tipoDocumento: string;
  nroDocumento: string;
  tiempoRestanteSegundos: number;
  accesosUtilizados: number;
  cantMaxAccesos: number;
  bloquesCompletados: number;
  totalBloques: number;
  numeroBloqueARetomar: number;
  instrucciones: string | null;
}

export interface OpcionCuestionarioDTO {
  idOpcion: number;
  orden: number;
  descripcion: string;
}

export interface PreguntaCuestionarioDTO {
  idPregunta: number;
  numeroCorrelativo: number;
  enunciado: string;
  opciones: OpcionCuestionarioDTO[];
}

export interface BloquePreguntasDTO {
  cuestionarioId: number;
  candidatoNombre: string;
  puestoNombre: string;
  empresaNombre: string;
  tipoDocumento: string;
  nroDocumento: string;
  numeroBloque: number;
  totalBloques: number;
  numeroPreguntaInicial: number;
  totalPreguntas: number;
  tiempoRestanteSegundos: number;
  accesoActual: number;
  cantMaxAccesos: number;
  preguntas: PreguntaCuestionarioDTO[];
}

export interface RespuestaDTO {
  idPregunta: number;
  idOpcion: number;
}

export interface CuestionarioCerradoDTO {
  cuestionarioId: number;
  estado: EstadoCuestionario;
  motivo: MotivoCierre;
  mensaje: string;
  fechaHoraFinalizacion: string | null;
  candidatoNombre: string;
  puestoNombre: string;
  empresaNombre: string;
  tipoDocumento: string;
  nroDocumento: string;
  tiempoMaximoMinutos: number;
  tiempoMaxActivoMinutos: number;
  accesosUtilizados: number;
  cantMaxAccesos: number;
  tiempoOcupadoSegundos: number;
  preguntasContestadas: number;
  bloquesCompletados: number;
  totalBloques: number;
}

export interface CuestionarioFinalizadoDTO {
  cuestionarioId: number;
  candidatoNombre: string;
  puestoNombre: string;
  empresaNombre: string;
  tipoDocumento: string;
  nroDocumento: string;
  fechaHoraFinalizacion: string | null;
  accesosUtilizados: number;
  cantMaxAccesos: number;
  tiempoOcupadoSegundos: number;
  preguntasContestadas: number;
  totalBloques: number;
}

export interface EstadoSesionCuestionarioDTO {
  tipo: TipoEstadoSesion;
  cierre: CuestionarioCerradoDTO | null;
  instrucciones: InstruccionesCuestionarioDTO | null;
  resumenReanudacion: ResumenReanudacionDTO | null;
}

export interface ResultadoEnvioBloqueDTO {
  finalizado: boolean;
  siguienteBloque: BloquePreguntasDTO | null;
  resumenFinalizacion: CuestionarioFinalizadoDTO | null;
}

export interface CuestionarioHeaderInfo {
  candidatoNombre: string;
  puestoNombre: string;
  empresaNombre: string;
  tipoDocumento: string;
  nroDocumento: string;
}
