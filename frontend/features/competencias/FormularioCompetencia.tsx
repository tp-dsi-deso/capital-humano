"use client";

import React, { useEffect, useMemo, useState } from "react";
import { useRouter } from "next/navigation";
import {
  Button, Card, ConfirmModal, FeedbackModal, FormField,
  Navbar, PageHeader, TextareaInput, TextInput, UnsavedChangesModal,
} from "@/components/ui";
import { ApiNegocioError } from "@/lib/apiClient";
import { emitirAlertaSonoraSuave } from "@/lib/soundAlert";
import { crearCompetencia } from "@/services/competenciaService";
import { PanelFactoresCompetencia } from "./PanelFactoresCompetencia";
import {
  construirCompetenciaAltaDTO, crearFilaFactor,
  MAX_DESCRIPCION_COMPETENCIA, MAX_NOMBRE_COMPETENCIA,
  obtenerUidsFactoresDuplicados, serializarEstadoCompetencia,
  validarFormularioCompetencia, type CompetenciaFieldErrors,
  type FactorFormRow, type FactorRowError,
} from "./competenciaFormHelpers";

const ESTADO_VACIO = serializarEstadoCompetencia("", "", []);

/**
 * Formulario de alta de competencia y sus factores asociados (CU 13 y CU 17).
 */
export function FormularioCompetencia() {
  const router = useRouter();
  const [nombre, setNombre] = useState("");
  const [descripcion, setDescripcion] = useState("");
  const [factores, setFactores] = useState<FactorFormRow[]>([]);
  const [expandedUids, setExpandedUids] = useState<Set<string>>(() => new Set());
  const [fieldErrors, setFieldErrors] = useState<CompetenciaFieldErrors>({});
  const [rowErrors, setRowErrors] = useState<Record<string, FactorRowError>>({});
  const [estadoInicial, setEstadoInicial] = useState(ESTADO_VACIO);

  const [guardando, setGuardando] = useState(false);
  const [modalSinFactores, setModalSinFactores] = useState(false);
  const [modalError, setModalError] = useState<string | null>(null);
  const [modalExito, setModalExito] = useState<string | null>(null);
  const [destinoPendiente, setDestinoPendiente] = useState<string | null>(null);

  const duplicateUids = useMemo(() => obtenerUidsFactoresDuplicados(factores), [factores]);
  const estadoActual = useMemo(() => serializarEstadoCompetencia(nombre, descripcion, factores), [nombre, descripcion, factores]);
  const hayCambios = estadoActual !== estadoInicial;
  const visualmenteListo = useMemo(() => validarFormularioCompetencia(nombre, descripcion, factores).valido, [nombre, descripcion, factores]);

  useEffect(() => {
    if (!hayCambios || guardando) return;
    const onBeforeUnload = (e: BeforeUnloadEvent) => { e.preventDefault(); };
    window.addEventListener("beforeunload", onBeforeUnload);
    return () => window.removeEventListener("beforeunload", onBeforeUnload);
  }, [hayCambios, guardando]);

  const navegarConGuardia = (href: string) => {
    if (hayCambios && !modalExito) { setDestinoPendiente(href); return; }
    router.push(href);
  };

  const limpiarParaNuevaAlta = () => {
    setNombre(""); setDescripcion(""); setFactores([]);
    setExpandedUids(new Set()); setFieldErrors({}); setRowErrors({});
    setModalExito(null); setEstadoInicial(ESTADO_VACIO);
  };

  const handleAgregarFactor = () => {
    const nuevo = crearFilaFactor();
    setFactores((prev) => [...prev, nuevo]);
    setExpandedUids(new Set([nuevo.uid]));
  };

  const handleToggleFactor = (uid: string) => {
    setExpandedUids((prev) => (prev.has(uid) ? new Set() : new Set([uid])));
  };

  const handleCambiarFactor = (
    uid: string,
    campo: "nombre" | "descripcion",
    valor: string
  ) => {
    setFactores((prev) =>
      prev.map((f) => (f.uid === uid ? { ...f, [campo]: valor } : f))
    );
    setRowErrors((prev) =>
      prev[uid]?.[campo]
        ? { ...prev, [uid]: { ...prev[uid], [campo]: undefined } }
        : prev
    );
  };

  const handleMoverFactor = (desde: number, hacia: number) => {
    setFactores((prev) => {
      if (hacia < 0 || hacia >= prev.length || desde === hacia) return prev;
      const copia = [...prev];
      const [movido] = copia.splice(desde, 1);
      copia.splice(hacia, 0, movido);
      return copia;
    });
  };

  const handleEliminarFactor = (uid: string) => {
    setFactores((prev) => prev.filter((f) => f.uid !== uid));
    setExpandedUids((prev) => {
      const next = new Set(prev);
      next.delete(uid);
      return next;
    });
    setRowErrors((prev) => {
      const next = { ...prev };
      delete next[uid];
      return next;
    });
  };

  const persistirCompetencia = async () => {
    setGuardando(true);
    try {
      const creada = await crearCompetencia(
        construirCompetenciaAltaDTO(nombre, descripcion, factores)
      );
      setModalSinFactores(false);
      setEstadoInicial(estadoActual);
      setModalExito(creada.nombre);
    } catch (err: unknown) {
      setModalSinFactores(false);
      emitirAlertaSonoraSuave();
      const mensaje =
        err instanceof Error ? err.message : "No se pudo registrar la competencia.";
      if (err instanceof ApiNegocioError && err.codigo === "COMPETENCIA_NOMBRE_DUPLICADO") {
        setFieldErrors((prev) => ({ ...prev, nombre: mensaje }));
      }
      setModalError(mensaje);
    } finally {
      setGuardando(false);
    }
  };

  const handleGuardar = (e: React.FormEvent) => {
    e.preventDefault();
    const res = validarFormularioCompetencia(nombre, descripcion, factores);
    if (!res.valido) {
      setFieldErrors(res.fieldErrors);
      setRowErrors(res.rowErrors);
      if (res.uidsConErrorDescripcion.length > 0) {
        setExpandedUids((prev) => new Set([...prev, ...res.uidsConErrorDescripcion]));
      }
      emitirAlertaSonoraSuave();
      return;
    }
    setFieldErrors({});
    setRowErrors({});
    if (factores.length === 0) {
      setModalSinFactores(true);
      return;
    }
    void persistirCompetencia();
  };

  return (
    <div className="min-h-screen flex flex-col bg-competencias-surface">
      <Navbar activeSection="competencias" onNavigate={navegarConGuardia} />
      <main className="mx-auto w-full max-w-[1440px] flex-1 px-3 sm:px-4 min-[1280px]:px-6 2xl:px-8 py-5 sm:py-6 animate-view-enter">
        <PageHeader breadcrumbParent={{ label: "Gestor de competencias", onClick: () => navegarConGuardia("/competencias") }} title="Agregar competencia" subtitle="Complete los datos de la competencia y agregue sus factores asociados en el orden deseado." onBack={() => navegarConGuardia("/competencias")} />
        <form onSubmit={handleGuardar} noValidate>
          <div className="grid grid-cols-1 min-[920px]:grid-cols-[minmax(320px,0.88fr)_minmax(0,1.45fr)] gap-5 items-stretch">
            <Card className="flex flex-col p-4 min-[1280px]:p-5">
              <h2 className="titulo-h3 text-center text-[var(--texto-primario)] mb-4">Datos de la competencia</h2>
              <div className="flex flex-col gap-3.5 flex-1">
                <FormField label="Nombre" htmlFor="comp-nombre" required error={fieldErrors.nombre}>
                  <TextInput id="comp-nombre" maxLength={MAX_NOMBRE_COMPETENCIA} placeholder="Escriba el nombre de la competencia" value={nombre} disabled={guardando} hasError={Boolean(fieldErrors.nombre)} onChange={(e) => { setNombre(e.target.value); setFieldErrors((p) => ({ ...p, nombre: undefined })); }} />
                </FormField>
                <FormField label="Descripción" htmlFor="comp-descripcion" required error={fieldErrors.descripcion}>
                  <TextareaInput id="comp-descripcion" rows={5} maxLength={MAX_DESCRIPCION_COMPETENCIA} placeholder="Escriba la descripción de la competencia" value={descripcion} disabled={guardando} hasError={Boolean(fieldErrors.descripcion)} onChange={(e) => { setDescripcion(e.target.value); setFieldErrors((p) => ({ ...p, descripcion: undefined })); }} />
                </FormField>
              </div>
            </Card>
            <PanelFactoresCompetencia factores={factores} expandedUids={expandedUids} rowErrors={rowErrors} duplicateUids={duplicateUids} disabled={guardando} onAgregar={handleAgregarFactor} onToggle={handleToggleFactor} onCambiar={handleCambiarFactor} onMover={handleMoverFactor} onEliminar={handleEliminarFactor} />
          </div>
          <div className="mt-6 flex items-center justify-center gap-4">
            <Button variant="secondary" disabled={guardando} onClick={() => navegarConGuardia("/competencias")}>Cancelar</Button>
            <Button type="submit" variant="primary" softDisabled={!visualmenteListo} disabled={guardando}>{guardando ? "Guardando..." : "Guardar competencia"}</Button>
          </div>
        </form>
      </main>
      <ConfirmModal open={modalSinFactores} variant="warning" title="Guardar competencia sin factores" message="La competencia no podrá ser evaluada porque no tiene al menos un factor asociado y, por lo tanto, no se podrá crear un cuestionario para los puestos que la incluyan. ¿Desea guardarla de todos modos?" cancelLabel="Volver a editar" confirmLabel="Guardar de todos modos" loading={guardando} onCancel={() => setModalSinFactores(false)} onConfirm={() => void persistirCompetencia()} />
      <FeedbackModal open={Boolean(modalError)} variant="error" title="No se pudo crear la competencia" message={modalError ?? ""} onClose={() => setModalError(null)} />
      <ConfirmModal open={Boolean(modalExito)} variant="success" title="¡Competencia guardada con éxito!" message={`La competencia "${modalExito}" se ha registrado correctamente en el sistema. ¿Desea cargar otra competencia?`} cancelLabel="Volver" confirmLabel="Cargar otra" onCancel={() => { setModalExito(null); router.push("/competencias"); }} onConfirm={limpiarParaNuevaAlta} />
      <UnsavedChangesModal open={Boolean(destinoPendiente)} onStay={() => setDestinoPendiente(null)} onDiscard={() => { const dest = destinoPendiente || "/competencias"; setDestinoPendiente(null); router.push(dest); }} />
    </div>
  );
}
