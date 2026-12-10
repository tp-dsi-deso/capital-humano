import React, { useId } from "react";
import type { IconProps } from "@/components/ui";

/**
 * Íconos vectoriales del menú principal del consultor
 * (accesos rápidos del sector Gestión e indicadores del acordeón de redacción).
 */

export function CrearPreguntaIcon({
  size = 56,
  className = "",
  ...props
}: IconProps) {
  return (
    <svg
      width={size}
      height={size}
      viewBox="0 0 66 66"
      fill="none"
      xmlns="http://www.w3.org/2000/svg"
      className={className}
      aria-hidden="true"
      {...props}
    >
      <path
        d="M24.9975 24.75C25.644 22.9121 26.9202 21.3623 28.5999 20.3751C30.2796 19.3879 32.2545 19.0271 34.1747 19.3565C36.095 19.6858 37.8367 20.6842 39.0915 22.1747C40.3462 23.6652 41.0329 25.5517 41.03 27.5C41.03 33 32.78 35.75 32.78 35.75M33 46.75H33.0275M60.5 33C60.5 48.1878 48.1878 60.5 33 60.5C17.8122 60.5 5.5 48.1878 5.5 33C5.5 17.8122 17.8122 5.5 33 5.5C48.1878 5.5 60.5 17.8122 60.5 33Z"
        stroke="currentColor"
        strokeWidth="6"
        strokeLinecap="round"
        strokeLinejoin="round"
      />
    </svg>
  );
}

export function CrearCompetenciaFactoresIcon({
  size = 56,
  className = "",
  ...props
}: IconProps) {
  return (
    <svg
      width={size}
      height={size}
      viewBox="0 0 66 66"
      fill="none"
      xmlns="http://www.w3.org/2000/svg"
      className={className}
      aria-hidden="true"
      {...props}
    >
      <path
        d="M46.75 44H57.75C59.2688 44 60.5 45.2312 60.5 46.75V57.75C60.5 59.2688 59.2688 60.5 57.75 60.5H46.75C45.2312 60.5 44 59.2688 44 57.75V46.75C44 45.2312 45.2312 44 46.75 44Z"
        stroke="currentColor"
        strokeWidth="6"
        strokeLinecap="round"
        strokeLinejoin="round"
      />
      <path
        d="M8.25 44H19.25C20.7688 44 22 45.2312 22 46.75V57.75C22 59.2688 20.7688 60.5 19.25 60.5H8.25C6.73122 60.5 5.5 59.2688 5.5 57.75V46.75C5.5 45.2312 6.73122 44 8.25 44Z"
        stroke="currentColor"
        strokeWidth="6"
        strokeLinecap="round"
        strokeLinejoin="round"
      />
      <path
        d="M27.5 5.5H38.5C40.0188 5.5 41.25 6.73122 41.25 8.25V19.25C41.25 20.7688 40.0188 22 38.5 22H27.5C25.9812 22 24.75 20.7688 24.75 19.25V8.25C24.75 6.73122 25.9812 5.5 27.5 5.5Z"
        stroke="currentColor"
        strokeWidth="6"
        strokeLinecap="round"
        strokeLinejoin="round"
      />
      <path
        d="M13.75 44V35.75C13.75 35.0207 14.0397 34.3212 14.5555 33.8055C15.0712 33.2897 15.7707 33 16.5 33H49.5C50.2293 33 50.9288 33.2897 51.4445 33.8055C51.9603 34.3212 52.25 35.0207 52.25 35.75V44"
        stroke="currentColor"
        strokeWidth="6"
        strokeLinecap="round"
        strokeLinejoin="round"
      />
      <path
        d="M33 33V22"
        stroke="currentColor"
        strokeWidth="6"
        strokeLinecap="round"
        strokeLinejoin="round"
      />
    </svg>
  );
}

export function CrearPuestoIcon({
  size = 56,
  className = "",
  ...props
}: IconProps) {
  return (
    <svg
      width={size}
      height={size}
      viewBox="0 0 66 66"
      fill="none"
      xmlns="http://www.w3.org/2000/svg"
      className={className}
      aria-hidden="true"
      {...props}
    >
      <path
        d="M44 55V11C44 9.54131 43.4205 8.14236 42.3891 7.11091C41.3576 6.07946 39.9587 5.5 38.5 5.5H27.5C26.0413 5.5 24.6424 6.07946 23.6109 7.11091C22.5795 8.14236 22 9.54131 22 11V55"
        stroke="currentColor"
        strokeWidth="6"
        strokeLinecap="round"
        strokeLinejoin="round"
      />
      <path
        d="M11 16.5H55C58.0376 16.5 60.5 18.9624 60.5 22V49.5C60.5 52.5376 58.0376 55 55 55H11C7.96243 55 5.5 52.5376 5.5 49.5V22C5.5 18.9624 7.96243 16.5 11 16.5Z"
        stroke="currentColor"
        strokeWidth="6"
        strokeLinecap="round"
        strokeLinejoin="round"
      />
    </svg>
  );
}

export function CrearEvaluacionIcon({
  size = 56,
  className = "",
  ...props
}: IconProps) {
  return (
    <svg
      width={size}
      height={size}
      viewBox="0 0 66 66"
      fill="none"
      xmlns="http://www.w3.org/2000/svg"
      className={className}
      aria-hidden="true"
      {...props}
    >
      <path
        d="M24.75 5.5H41.25C42.7688 5.5 44 6.73122 44 8.25V13.75C44 15.2688 42.7688 16.5 41.25 16.5H24.75C23.2312 16.5 22 15.2688 22 13.75V8.25C22 6.73122 23.2312 5.5 24.75 5.5Z"
        stroke="currentColor"
        strokeWidth="6"
        strokeLinecap="round"
        strokeLinejoin="round"
      />
      <path
        d="M44 11H49.5C50.9587 11 52.3576 11.5795 53.3891 12.6109C54.4205 13.6424 55 15.0413 55 16.5V55C55 56.4587 54.4205 57.8576 53.3891 58.8891C52.3576 59.9205 50.9587 60.5 49.5 60.5H16.5C15.0413 60.5 13.6424 59.9205 12.6109 58.8891C11.5795 57.8576 11 56.4587 11 55V16.5C11 15.0413 11.5795 13.6424 12.6109 12.6109C13.6424 11.5795 15.0413 11 16.5 11H22"
        stroke="currentColor"
        strokeWidth="6"
        strokeLinecap="round"
        strokeLinejoin="round"
      />
      <path
        d="M24.75 38.5L30.25 44L41.25 33"
        stroke="currentColor"
        strokeWidth="6"
        strokeLinecap="round"
        strokeLinejoin="round"
      />
    </svg>
  );
}

export function EmitirOrdenMeritoIcon({
  size = 56,
  className = "",
  ...props
}: IconProps) {
  const clipId = useId();
  return (
    <svg
      width={size}
      height={size}
      viewBox="0 0 66 66"
      fill="none"
      xmlns="http://www.w3.org/2000/svg"
      className={className}
      aria-hidden="true"
      {...props}
    >
      <g clipPath={`url(#${clipId})`}>
        <path
          d="M22.5775 38.1975L19.25 63.25L33 55L46.75 63.25L43.4225 38.17M52.25 22C52.25 32.6315 43.6315 41.25 33 41.25C22.3685 41.25 13.75 32.6315 13.75 22C13.75 11.3685 22.3685 2.75 33 2.75C43.6315 2.75 52.25 11.3685 52.25 22Z"
          stroke="currentColor"
          strokeWidth="6"
          strokeLinecap="round"
          strokeLinejoin="round"
        />
      </g>
      <defs>
        <clipPath id={clipId}>
          <rect width="66" height="66" />
        </clipPath>
      </defs>
    </svg>
  );
}

export function ImportarCandidatosIcon({
  size = 56,
  className = "",
  ...props
}: IconProps) {
  return (
    <svg
      width={size}
      height={size}
      viewBox="0 0 66 66"
      fill="none"
      xmlns="http://www.w3.org/2000/svg"
      className={className}
      aria-hidden="true"
      {...props}
    >
      <path
        d="M16.5 60.5C15.0413 60.5 13.6424 59.9205 12.6109 58.8891C11.5795 57.8576 11 56.4587 11 55V11C11 9.54132 11.5795 8.14237 12.6109 7.11092C13.6424 6.07947 15.0413 5.50001 16.5 5.50001H38.5C39.3705 5.4986 40.2327 5.66941 41.037 6.00262C41.8412 6.33583 42.5716 6.82485 43.186 7.44151L53.053 17.3085C53.6713 17.9232 54.1617 18.6542 54.4959 19.4595C54.8301 20.2647 55.0014 21.1282 55 22V55C55 56.4587 54.4205 57.8576 53.3891 58.8891C52.3576 59.9205 50.9587 60.5 49.5 60.5H16.5Z"
        stroke="currentColor"
        strokeWidth="6"
        strokeLinecap="round"
        strokeLinejoin="round"
      />
      <path
        d="M38.5 5.5V19.25C38.5 19.9793 38.7897 20.6788 39.3055 21.1945C39.8212 21.7103 40.5207 22 41.25 22H55"
        stroke="currentColor"
        strokeWidth="6"
        strokeLinecap="round"
        strokeLinejoin="round"
      />
      <path
        d="M33 33V49.5"
        stroke="currentColor"
        strokeWidth="6"
        strokeLinecap="round"
        strokeLinejoin="round"
      />
      <path
        d="M41.25 41.25L33 33L24.75 41.25"
        stroke="currentColor"
        strokeWidth="6"
        strokeLinecap="round"
        strokeLinejoin="round"
      />
    </svg>
  );
}

export function GenerarReporteComparativoIcon({
  size = 56,
  className = "",
  ...props
}: IconProps) {
  const clipId = useId();
  return (
    <svg
      width={size}
      height={size}
      viewBox="0 0 66 66"
      fill="none"
      xmlns="http://www.w3.org/2000/svg"
      className={className}
      aria-hidden="true"
      {...props}
    >
      <g clipPath={`url(#${clipId})`}>
        <path
          d="M33 8.25L59.125 27.5L49.5 57.75H16.5L6.875 27.5L33 8.25Z"
          stroke="currentColor"
          strokeWidth="4"
          strokeLinecap="round"
          strokeLinejoin="round"
        />
        <path
          d="M33 20.625L48.125 31.625L41.25 46.75H23.375L17.875 31.625L33 20.625Z"
          stroke="currentColor"
          strokeWidth="4"
          strokeLinecap="round"
          strokeLinejoin="round"
        />
        <path
          d="M6.875 27.5L33 35.75L59.125 27.5"
          stroke="currentColor"
          strokeWidth="4"
          strokeLinecap="round"
          strokeLinejoin="round"
        />
        <path
          d="M33 8.25V35.75L49.5 57.75"
          stroke="currentColor"
          strokeWidth="4"
          strokeLinecap="round"
          strokeLinejoin="round"
        />
        <path
          d="M16.5 57.75L33 35.75"
          stroke="currentColor"
          strokeWidth="4"
          strokeLinecap="round"
          strokeLinejoin="round"
        />
      </g>
      <defs>
        <clipPath id={clipId}>
          <rect width="66" height="66" />
        </clipPath>
      </defs>
    </svg>
  );
}

export function TipPlusIcon({
  size = 12,
  className = "",
  ...props
}: IconProps) {
  return (
    <svg
      width={size}
      height={size}
      viewBox="0 0 12 12"
      fill="none"
      xmlns="http://www.w3.org/2000/svg"
      className={className}
      aria-hidden="true"
      {...props}
    >
      <path
        d="M5.66667 1V10.3333M1 5.66667H10.3333"
        stroke="currentColor"
        strokeWidth="2"
        strokeLinecap="round"
        strokeLinejoin="round"
      />
    </svg>
  );
}

export function TipMinusIcon({
  size = 15,
  className = "",
  ...props
}: IconProps) {
  return (
    <svg
      width={size}
      height={size}
      viewBox="0 0 16 16"
      fill="none"
      xmlns="http://www.w3.org/2000/svg"
      className={className}
      aria-hidden="true"
      {...props}
    >
      <path
        d="M3.33331 8H12.6666"
        stroke="currentColor"
        strokeWidth="2"
        strokeLinecap="round"
        strokeLinejoin="round"
      />
    </svg>
  );
}
