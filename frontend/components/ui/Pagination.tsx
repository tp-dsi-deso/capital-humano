"use client";

import React from "react";
import {
  ChevronDownSmallIcon,
  ChevronLeftIcon,
  ChevronRightIcon,
} from "./Icons";

export interface PaginationProps {
  pageSize: number;
  pageSizeOptions?: number[];
  onPageSizeChange: (size: number) => void;
  totalItems: number;
  currentPage: number;
  onPageChange: (page: number) => void;
  className?: string;
}

export function Pagination({
  pageSize,
  pageSizeOptions = [5, 10, 20, 50],
  onPageSizeChange,
  totalItems,
  currentPage,
  onPageChange,
  className = "",
}: PaginationProps) {
  const totalPages = totalItems === 0 ? 0 : Math.ceil(totalItems / pageSize);
  const displayPage = totalItems === 0 ? 0 : currentPage;
  const canGoPrev = totalItems > 0 && currentPage > 1;
  const canGoNext = totalItems > 0 && currentPage < totalPages;

  return (
    <div
      className={`flex flex-wrap items-center justify-between gap-3 pt-3 text-[13px] ${className}`}
    >
      <div className="flex items-center gap-2.5">
        <span className="text-[var(--texto-primario)] font-medium">
          Filas por página:
        </span>
        <div className="relative">
          <select
            aria-label="Filas por página"
            value={pageSize}
            onChange={(e) => onPageSizeChange(Number(e.target.value))}
            className="appearance-none rounded-[6px] border border-[var(--borde-medio)] bg-[var(--superficie-primaria)] pl-2.5 pr-7 py-1 text-[13px] text-[var(--texto-primario)] cursor-pointer focus:outline-none focus:border-[var(--brand-primario-fuerte)]"
          >
            {pageSizeOptions.map((opt) => (
              <option key={opt} value={opt}>
                {opt}
              </option>
            ))}
          </select>
          <span className="pointer-events-none absolute right-2 top-1/2 -translate-y-1/2 text-[var(--texto-secundario)]">
            <ChevronDownSmallIcon size={9} />
          </span>
        </div>
        <span className="leyenda ml-1">
          {totalItems}{" "}
          {totalItems === 1 ? "resultado total" : "resultados totales"}
        </span>
      </div>

      <div className="flex items-center gap-2.5">
        <span className="leyenda">
          Pág. {displayPage} de {totalPages}
        </span>
        <div className="flex items-center gap-1.5">
          <button
            type="button"
            disabled={!canGoPrev}
            onClick={() => canGoPrev && onPageChange(currentPage - 1)}
            aria-label="Página anterior"
            className={[
              "inline-flex h-8 w-8 items-center justify-center rounded-[7px] text-white transition-colors ch-shadow-btn",
              canGoPrev
                ? "bg-[var(--brand-primario-fuerte)] hover:bg-[var(--brand-primario-hover)] cursor-pointer"
                : "bg-[var(--brand-primario-disabled)] cursor-not-allowed",
            ].join(" ")}
          >
            <ChevronLeftIcon size={8} />
          </button>
          <button
            type="button"
            disabled={!canGoNext}
            onClick={() => canGoNext && onPageChange(currentPage + 1)}
            aria-label="Página siguiente"
            className={[
              "inline-flex h-8 w-8 items-center justify-center rounded-[7px] text-white transition-colors ch-shadow-btn",
              canGoNext
                ? "bg-[var(--brand-primario-fuerte)] hover:bg-[var(--brand-primario-hover)] cursor-pointer"
                : "bg-[var(--brand-primario-disabled)] cursor-not-allowed",
            ].join(" ")}
          >
            <ChevronRightIcon size={8} />
          </button>
        </div>
      </div>
    </div>
  );
}
