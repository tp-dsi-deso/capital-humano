/**
 * Representa un archivo binario descargado desde la API junto a su nombre sugerido.
 */
export interface ArchivoExportado {
  blob: Blob;
  nombreArchivo: string;
}

/**
 * Extrae el nombre de archivo del encabezado HTTP Content-Disposition.
 * Si el header no está presente o no es válido, devuelve `fallback`.
 */
export function extraerNombreArchivo(
  contentDisposition: string | null,
  fallback: string,
): string {
  if (!contentDisposition) return fallback;

  const utf8Match = contentDisposition.match(/filename\*=UTF-8''([^;\n]+)/i);
  if (utf8Match?.[1]) {
    try {
      return decodeURIComponent(utf8Match[1].trim().replace(/^"|"$/g, ""));
    } catch {
      return utf8Match[1].trim().replace(/^"|"$/g, "");
    }
  }

  const asciiMatch = contentDisposition.match(/filename="?([^";\n]+)"?/i);
  if (asciiMatch?.[1]) {
    return asciiMatch[1].trim();
  }

  return fallback;
}

/**
 * Dispara la descarga local de un Blob en el navegador limpiando el ObjectURL.
 */
export function descargarBlobEnNavegador(
  blob: Blob,
  nombreArchivo: string,
): void {
  const url = URL.createObjectURL(blob);
  const link = document.createElement("a");
  link.href = url;
  link.download = nombreArchivo;
  document.body.appendChild(link);
  link.click();
  document.body.removeChild(link);
  window.setTimeout(() => URL.revokeObjectURL(url), 1000);
}
