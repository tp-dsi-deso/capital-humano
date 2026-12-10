"use client";

import React, { useEffect, useRef } from "react";
import { RefreshIcon } from "./Icons";

export interface RefreshButtonProps {
  disabled?: boolean;
  loading?: boolean;
  onClick?: () => void;
  ariaLabel?: string;
  title?: string;
  size?: number;
  className?: string;
}

/**
 * Botón de actualización con rotación fluida (requestAnimationFrame) que gira
 * continuamente mientras `loading` es true y desacelera hasta volver a 0°.
 */
export function RefreshButton({
  disabled = false,
  loading = false,
  onClick,
  ariaLabel = "Actualizar",
  title,
  size = 28,
  className = "",
}: RefreshButtonProps) {
  const iconWrapRef = useRef<HTMLSpanElement | null>(null);
  const loadingRef = useRef(loading);

  const animRef = useRef<{
    rafId: number | null;
    phase: "idle" | "spinning" | "decelerating";
    angle: number;
    velocity: number;
    lastTime: number;
    spinStartedAt: number;
    decelStartAngle: number;
    decelDistance: number;
    decelDuration: number;
    decelElapsed: number;
  }>({
    rafId: null,
    phase: "idle",
    angle: 0,
    velocity: 0,
    lastTime: 0,
    spinStartedAt: 0,
    decelStartAngle: 0,
    decelDistance: 0,
    decelDuration: 0,
    decelElapsed: 0,
  });

  const applyTransform = (deg: number) => {
    if (iconWrapRef.current) {
      iconWrapRef.current.style.transform = `rotate(${deg}deg)`;
    }
  };

  const startPhysicsLoop = () => {
    const state = animRef.current;
    if (state.rafId !== null) return;

    const MAX_SPEED = 640;
    const ACCEL_RATE = 6.2;
    const MIN_SPIN_MS = 260;
    const DECEL_POWER = 2.4;

    const step = () => {
      const now = performance.now();
      if (state.lastTime === 0) {
        state.lastTime = now;
      }
      const dt = Math.min(Math.max((now - state.lastTime) / 1000, 0.001), 0.05);
      state.lastTime = now;

      if (state.phase === "spinning") {
        const blend = 1 - Math.exp(-ACCEL_RATE * dt);
        state.velocity += (MAX_SPEED - state.velocity) * blend;
        state.angle += state.velocity * dt;
        applyTransform(state.angle);

        const elapsedSpin = now - state.spinStartedAt;
        if (!loadingRef.current && elapsedSpin >= MIN_SPIN_MS) {
          const currentVel = Math.max(state.velocity, 200);
          const minStopTravel = Math.max(currentVel * 0.36, 175);
          const targetAngle =
            Math.ceil((state.angle + minStopTravel) / 360) * 360;
          const distance = targetAngle - state.angle;

          state.phase = "decelerating";
          state.decelStartAngle = state.angle;
          state.decelDistance = distance;
          state.decelDuration = Math.min(
            Math.max((DECEL_POWER * distance) / currentVel, 0.5),
            1.45
          );
          state.decelElapsed = 0;
        }
      } else if (state.phase === "decelerating") {
        if (loadingRef.current) {
          state.phase = "spinning";
          state.spinStartedAt = now;
        } else {
          state.decelElapsed += dt;
          const u = Math.min(state.decelElapsed / state.decelDuration, 1);
          const oneMinusU = 1 - u;
          const eased = 1 - Math.pow(oneMinusU, DECEL_POWER);

          state.angle = state.decelStartAngle + state.decelDistance * eased;
          state.velocity =
            ((DECEL_POWER * state.decelDistance) / state.decelDuration) *
            Math.pow(oneMinusU, DECEL_POWER - 1);

          applyTransform(state.angle);

          if (u >= 1) {
            state.phase = "idle";
            state.angle = 0;
            state.velocity = 0;
            state.lastTime = 0;
            applyTransform(0);
            state.rafId = null;
            return;
          }
        }
      } else {
        state.rafId = null;
        return;
      }

      state.rafId = window.requestAnimationFrame(step);
    };

    state.lastTime = performance.now();
    state.rafId = window.requestAnimationFrame(step);
  };

  const triggerSpin = () => {
    if (typeof window === "undefined") return;
    const state = animRef.current;
    state.phase = "spinning";
    state.spinStartedAt = performance.now();
    startPhysicsLoop();
  };

  useEffect(() => {
    loadingRef.current = loading;
    if (loading) {
      triggerSpin();
    }
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [loading]);

  useEffect(() => {
    return () => {
      if (animRef.current.rafId !== null) {
        window.cancelAnimationFrame(animRef.current.rafId);
      }
    };
  }, []);

  const handleClick = () => {
    if (disabled) return;
    triggerSpin();
    onClick?.();
  };

  return (
    <button
      type="button"
      disabled={disabled}
      onClick={handleClick}
      aria-label={ariaLabel}
      aria-busy={loading || undefined}
      title={title}
      className={[
        "inline-flex h-10 w-10 items-center justify-center rounded-full transition-all duration-150",
        disabled
          ? "text-[var(--brand-primario-disabled)] cursor-not-allowed"
          : "text-[var(--brand-primario-fuerte)] hover:bg-[var(--brand-primario-fuerte)]/10 active:scale-95 cursor-pointer",
        className,
      ].join(" ")}
    >
      <span
        ref={iconWrapRef}
        className="inline-flex items-center justify-center origin-center will-change-transform"
      >
        <RefreshIcon size={size} />
      </span>
    </button>
  );
}
