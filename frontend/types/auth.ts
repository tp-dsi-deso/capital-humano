/**
 * DTOs y tipos de sesión para el login de consultor y candidato (Autenticar usuario).
 * Alineados 1:1 con los Java records del backend `capital-humano`:
 * - LoginConsultorRequestDTO.java
 * - LoginCandidatoRequestDTO.java
 * - LoginResponseDTO.java
 */

export type PerfilUsuario = "CONSULTOR" | "CANDIDATO";

export type TipoDocumento = "DNI" | "LE" | "LC" | "PP";

export interface LoginConsultorRequestDTO {
  usuario: string;
  password: string;
}

export interface LoginCandidatoRequestDTO {
  tipoDocumento: TipoDocumento;
  nroDocumento: string;
  clave: string;
}

export interface LoginResponseDTO {
  idUsuario: number;
  nombreCompleto: string;
  permisos: PerfilUsuario;
  exito: boolean;
  mensaje: string;
  cuestionarioId: number | null;
  usuarioIdLdap: string | null;
}

/**
 * Datos de sesión persistidos en el navegador para un consultor autenticado.
 */
export interface SesionConsultor {
  idUsuario: number;
  nombreCompleto: string;
  usuarioIdLdap: string;
  permisos: "CONSULTOR";
}

/**
 * Datos de sesión persistidos en la pestaña para un candidato autenticado.
 */
export interface SesionCandidato {
  idUsuario: number;
  nombreCompleto: string;
  cuestionarioId: number;
  permisos: "CANDIDATO";
}
