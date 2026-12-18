import { API_BASE_URL, ejecutarFetch, parseApiError } from "@/lib/apiClient";
import type {
  LoginCandidatoRequestDTO,
  LoginConsultorRequestDTO,
  LoginResponseDTO,
} from "@/types/auth";

/**
 * HTTP POST /auth/consultor/login
 * Inicia sesión como consultor y recibe la cookie de sesión HTTP (`JSESSIONID`).
 */
export async function loginConsultor(
  credenciales: LoginConsultorRequestDTO
): Promise<LoginResponseDTO> {
  const res = await ejecutarFetch(`${API_BASE_URL}/auth/consultor/login`, {
    method: "POST",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify(credenciales),
    cache: "no-store",
  });
  if (!res.ok) {
    throw await parseApiError(
      res,
      "No se pudo iniciar sesión. Intente nuevamente."
    );
  }
  return (await res.json()) as LoginResponseDTO;
}

/**
 * HTTP POST /auth/candidato/login
 * Inicia sesión como candidato y recibe el cuestionario asociado junto a la cookie `JSESSIONID`.
 */
export async function loginCandidato(
  credenciales: LoginCandidatoRequestDTO
): Promise<LoginResponseDTO> {
  const res = await ejecutarFetch(`${API_BASE_URL}/auth/candidato/login`, {
    method: "POST",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify(credenciales),
    cache: "no-store",
  });
  if (!res.ok) {
    throw await parseApiError(
      res,
      "No se pudo iniciar sesión. Intente nuevamente."
    );
  }
  return (await res.json()) as LoginResponseDTO;
}

/**
 * HTTP GET /auth/me
 * Consulta la sesión activa en el backend. Devuelve `null` si no hay sesión (`401`).
 */
export async function obtenerSesionActual(): Promise<LoginResponseDTO | null> {
  const res = await ejecutarFetch(`${API_BASE_URL}/auth/me`, {
    cache: "no-store",
  });
  if (res.status === 401) {
    return null;
  }
  if (!res.ok) {
    throw await parseApiError(res, "No se pudo verificar la sesión activa.");
  }
  return (await res.json()) as LoginResponseDTO;
}

/**
 * HTTP POST /auth/logout
 * Invalida la sesión HTTP activa en el servidor (`204 No Content`).
 */
export async function cerrarSesion(): Promise<void> {
  const res = await ejecutarFetch(`${API_BASE_URL}/auth/logout`, {
    method: "POST",
    cache: "no-store",
  });
  if (!res.ok && res.status !== 401) {
    throw await parseApiError(res, "No se pudo cerrar la sesión.");
  }
}
