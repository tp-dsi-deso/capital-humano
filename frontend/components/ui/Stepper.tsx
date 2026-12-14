import React from "react";
import { CheckIcon } from "./Icons";

export interface StepItem {
  number: number;
  label: string;
}

export interface StepperProps {
  steps: StepItem[];
  currentStep: number;
  className?: string;
}

export function Stepper({ steps, currentStep, className = "" }: StepperProps) {
  return (
    <nav
      aria-label="Progreso de evaluación"
      className={`flex items-center gap-2 sm:gap-3 ${className}`}
    >
      {steps.map((step, index) => {
        const isCompleted = step.number < currentStep;
        const isActive = step.number === currentStep;
        const isLast = index === steps.length - 1;

        return (
          <React.Fragment key={step.number}>
            <div className="flex items-center gap-2">
              <div
                aria-current={isActive ? "step" : undefined}
                className={[
                  "flex h-7 w-7 items-center justify-center rounded-full border-2 text-[14px] font-semibold transition-colors",
                  isCompleted
                    ? "border-[var(--estado-exito-fuerte)] text-[var(--estado-exito-fuerte)] bg-white"
                    : isActive
                    ? "border-[var(--brand-primario-fuerte)] text-[var(--brand-primario-fuerte)] bg-white"
                    : "border-[var(--stepper-inactivo-borde)] text-[var(--texto-inactivo)] bg-white",
                ].join(" ")}
              >
                {isCompleted ? <CheckIcon size={14} /> : step.number}
              </div>
              <span
                className={[
                  "text-[14px] whitespace-nowrap",
                  isActive
                    ? "font-medium text-[var(--brand-primario-fuerte)]"
                    : isCompleted
                    ? "font-normal text-[var(--texto-secundario)]"
                    : "font-normal text-[var(--texto-inactivo)]",
                ].join(" ")}
              >
                {step.label}
              </span>
            </div>

            {!isLast && (
              <div
                className={[
                  "h-[2px] w-7 sm:w-9 rounded-full transition-colors",
                  isCompleted
                    ? "bg-[var(--estado-exito-fuerte)]/65"
                    : isActive
                    ? "bg-[var(--brand-primario-fuerte)]"
                    : "bg-[var(--stepper-inactivo-conector)]",
                ].join(" ")}
                aria-hidden="true"
              />
            )}
          </React.Fragment>
        );
      })}
    </nav>
  );
}
