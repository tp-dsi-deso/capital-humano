"use client";

import React from "react";
import { ArrowBackIcon, ChevronRightIcon } from "./Icons";

export interface PageHeaderProps {
  title: string;
  subtitle: string;
  breadcrumbParent?: {
    label: string;
    onClick?: () => void;
  };
  onBack?: () => void;
  rightSlot?: React.ReactNode;
}

export function PageHeader({
  title,
  subtitle,
  breadcrumbParent,
  onBack,
  rightSlot,
}: PageHeaderProps) {
  return (
    <div className="flex flex-col gap-3 min-[920px]:flex-row min-[920px]:items-center min-[920px]:justify-between mb-4 sm:mb-5">
      <div>
        <div className="flex flex-wrap items-center gap-2.5 sm:gap-3">
          {onBack && (
            <button
              type="button"
              onClick={onBack}
              aria-label="Volver"
              className="inline-flex items-center justify-center rounded-md p-1 text-[var(--texto-primario)] hover:bg-black/5 transition-colors cursor-pointer"
            >
              <ArrowBackIcon size={26} />
            </button>
          )}

          {breadcrumbParent && (
            <>
              <button
                type="button"
                onClick={breadcrumbParent.onClick ?? onBack}
                className="titulo-h1 font-normal text-[var(--texto-secundario)] hover:text-[var(--brand-primario-fuerte)] transition-colors cursor-pointer tracking-tight"
              >
                {breadcrumbParent.label}
              </button>
              <ChevronRightIcon
                size={9}
                className="text-[var(--texto-secundario)] mx-0.5 shrink-0"
              />
            </>
          )}

          <h1 className="titulo-h1 text-[var(--texto-primario)] tracking-tight">
            {title}
          </h1>
        </div>
        <p className="cuerpo-pequeno text-[var(--texto-primario)]/85 mt-1">
          {subtitle}
        </p>
      </div>

      {rightSlot && <div className="shrink-0">{rightSlot}</div>}
    </div>
  );
}
