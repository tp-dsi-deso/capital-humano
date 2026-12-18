/**
 * Persistencia local de la sesión activa en el navegador.
 *
 * Guarda únicamente una copia liviana de los datos del perfil para que la UI
 * mantenga el usuario visible tras recargar (F5) o abrir otra pestaña y para
 * que `apiClient` pueda enviar el header `X-Usuario-Ldap`.
 */
import type {
  LoginResponseDTO,
  SesionCandidato,
  SesionConsultor,
} from "@/types/auth";

// Claves con prefijo `ch_` para mantener consistencia con `cuestionarioUtils.ts`.
const CLAVE_SESION_CONSULTOR = "ch_sesion_consultor";
const CLAVE_SESION_CANDIDATO = "ch_sesion_candidato";

/**
 * Descarta valores primitivos y `null` antes de inspeccionar campos del JSON
 * recuperado desde el almacenamiento del navegador.
 */
function esObjeto(valor: unknown): valor is Record<string, unknown> {
  return typeof valor === "object" && valor !== null;
}

/**
 * Verifica que el objeto leído tenga la estructura esperada de un consultor.
 * Evita que datos viejos, incompletos o editados a mano en DevTools rompan la UI.
 */
function esSesionConsultor(valor: unknown): valor is SesionConsultor {
  if (!esObjeto(valor)) return false;
  return (
    typeof valor.idUsuario === "number" &&
    typeof valor.nombreCompleto === "string" &&
    typeof valor.usuarioIdLdap === "string" &&
    valor.usuarioIdLdap.trim().length > 0 &&
    valor.permisos === "CONSULTOR"
  );
}

/**
 * Verifica que el objeto leído tenga la estructura esperada de un candidato
 * (incluyendo un `cuestionarioId` numérico válido).
 */
function esSesionCandidato(valor: unknown): valor is SesionCandidato {
  if (!esObjeto(valor)) return false;
  return (
    typeof valor.idUsuario === "number" &&
    typeof valor.nombreCompleto === "string" &&
    typeof valor.cuestionarioId === "number" &&
    valor.permisos === "CANDIDATO"
  );
}

/**
 * Lee una clave de `localStorage` o `sessionStorage` y la parsea como JSON.
 * Devuelve `null` si no existe o si el contenido está corrupto.
 */
function leerJson(storage: Storage, clave: string): unknown {
  try {
    const raw = storage.getItem(clave);
    return raw ? (JSON.parse(raw) as unknown) : null;
  } catch {
    return null;
  }
}

/**
 * Adapta la respuesta general de `/auth/*` a {@link SesionConsultor}, descartando
 * campos que la UI no necesita persistir (como `mensaje` o `cuestionarioId`) y
 * normalizando el usuario LDAP a mayúsculas.
 */
export function extraerSesionConsultor(
  dto: LoginResponseDTO,
): SesionConsultor | null {
  if (dto.permisos !== "CONSULTOR" || !dto.usuarioIdLdap?.trim()) {
    return null;
  }
  return {
    idUsuario: dto.idUsuario,
    nombreCompleto: dto.nombreCompleto,
    usuarioIdLdap: dto.usuarioIdLdap.trim().toUpperCase(),
    permisos: "CONSULTOR",
  };
}

/**
 * Adapta la respuesta general de `/auth/*` a {@link SesionCandidato}, conservando
 * solo los datos necesarios para identificar al candidato y su cuestionario.
 */
export function extraerSesionCandidato(
  dto: LoginResponseDTO,
): SesionCandidato | null {
  if (dto.permisos !== "CANDIDATO" || typeof dto.cuestionarioId !== "number") {
    return null;
  }
  return {
    idUsuario: dto.idUsuario,
    nombreCompleto: dto.nombreCompleto,
    cuestionarioId: dto.cuestionarioId,
    permisos: "CANDIDATO",
  };
}

/**
 * Guarda la sesión del consultor en `localStorage` para compartirla entre pestañas
 * (incluyendo enlaces abiertos con `noopener,noreferrer`, como `/preguntas/alta`).
 */
export function guardarSesionConsultor(sesion: SesionConsultor): void {
  // Evita fallos durante el pre-renderizado en el servidor de Next.js (SSR).
  if (typeof window === "undefined") return;
  try {
    window.localStorage.setItem(CLAVE_SESION_CONSULTOR, JSON.stringify(sesion));
    // Una misma ventana comparte una única cookie `JSESSIONID`; al iniciar como
    // consultor, el backend invalida cualquier sesión previa de candidato.
    window.sessionStorage.removeItem(CLAVE_SESION_CANDIDATO);
  } catch {
    // Ignora restricciones de almacenamiento privado.
  }
}

/**
 * Recupera la sesión del consultor desde `localStorage`, o `null` si no existe o es inválida.
 */
export function obtenerSesionConsultor(): SesionConsultor | null {
  if (typeof window === "undefined") return null;
  const parsed = leerJson(window.localStorage, CLAVE_SESION_CONSULTOR);
  return esSesionConsultor(parsed) ? parsed : null;
}

/**
 * Elimina la sesión del consultor (al cerrar sesión o si el backend responde `401`).
 */
export function limpiarSesionConsultor(): void {
  if (typeof window === "undefined") return;
  try {
    window.localStorage.removeItem(CLAVE_SESION_CONSULTOR);
  } catch {
    // Ignora restricciones de almacenamiento privado.
  }
}

/**
 * Guarda la sesión del candidato en `sessionStorage` (aislada a la pestaña actual).
 */
export function guardarSesionCandidato(sesion: SesionCandidato): void {
  if (typeof window === "undefined") return;
  try {
    window.sessionStorage.setItem(
      CLAVE_SESION_CANDIDATO,
      JSON.stringify(sesion),
    );
    // Limpia la sesión de consultor en esta ventana para no mezclar datos UI
    // con la nueva cookie `JSESSIONID` emitida por el backend.
    window.localStorage.removeItem(CLAVE_SESION_CONSULTOR);
  } catch {
    // Ignora restricciones de almacenamiento privado.
  }
}

/**
 * Recupera la sesión del candidato desde `sessionStorage`, o `null` si no existe o es inválida.
 */
export function obtenerSesionCandidato(): SesionCandidato | null {
  if (typeof window === "undefined") return null;
  const parsed = leerJson(window.sessionStorage, CLAVE_SESION_CANDIDATO);
  return esSesionCandidato(parsed) ? parsed : null;
}

/**
 * Elimina la sesión del candidato (al cerrar sesión, finalizar o recibir `401`).
 */
export function limpiarSesionCandidato(): void {
  if (typeof window === "undefined") return;
  try {
    window.sessionStorage.removeItem(CLAVE_SESION_CANDIDATO);
  } catch {
    // Ignora restricciones de almacenamiento privado.
  }
}

/**
 * Convierte `"Apellido, Nombre"` (formato devuelto por el backend) en `"Nombre Apellido"`.
 */
export function formatearNombreUsuario(nombreCompleto: string): string {
  const partes = nombreCompleto
    .split(",")
    .map((parte) => parte.trim())
    .filter(Boolean);
  return partes.length === 2 ? `${partes[1]} ${partes[0]}` : nombreCompleto.trim();
}
