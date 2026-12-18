"use client";

import React, { useEffect, useMemo, useState } from "react";
import { useRouter } from "next/navigation";
import {
  Button, Card, ConfirmModal, FeedbackModal, FormField, LoadingState,
  Navbar, PageHeader, SelectInput, TextareaInput, TextInput, UnsavedChangesModal,
} from "@/components/ui";
import { ApiNegocioError } from "@/lib/apiClient";
import { emitirAlertaSonoraSuave } from "@/lib/soundAlert";
import { obtenerCompetencias } from "@/services/preguntaService";
import { crearPuesto, obtenerEmpresas } from "@/services/puestoService";
import type { CompetenciaCatalogoDTO } from "@/types/pregunta";
import type { EmpresaResponseDTO } from "@/types/puesto";
import { PanelCompetenciasPuesto } from "./PanelCompetenciasPuesto";
import {
  construirPuestoAltaDTO, crearFilaCompetencia, MAX_DESCRIPCION_PUESTO,
  MAX_NOMBRE_PUESTO, serializarEstadoPuesto, validarFormularioPuesto,
  type CompetenciaPuestoRow, type PuestoFieldErrors, type PuestoRowError,
} from "./puestoFormHelpers";

const ESTADO_VACIO = serializarEstadoPuesto("", "", "", []);

/** Formulario de alta de puesto (CU 09) con asociación opcional de competencias. */
export function FormularioPuesto() {
  const router = useRouter();
  const [empresas, setEmpresas] = useState<EmpresaResponseDTO[]>([]);
  const [competencias, setCompetencias] = useState<CompetenciaCatalogoDTO[]>([]);
  const [cargando, setCargando] = useState(true);
  const [errorCarga, setErrorCarga] = useState<string | null>(null);
  const [intentoCarga, setIntentoCarga] = useState(0);

  const [empresaId, setEmpresaId] = useState("");
  const [nombre, setNombre] = useState("");
  const [descripcion, setDescripcion] = useState("");
  const [filas, setFilas] = useState<CompetenciaPuestoRow[]>([]);
  const [fieldErrors, setFieldErrors] = useState<PuestoFieldErrors>({});
  const [rowErrors, setRowErrors] = useState<Record<string, PuestoRowError>>({});

  const [guardando, setGuardando] = useState(false);
  const [modalSinCompetencias, setModalSinCompetencias] = useState(false);
  const [modalError, setModalError] = useState<string | null>(null);
  const [modalExito, setModalExito] = useState<string | null>(null);
  const [destinoPendiente, setDestinoPendiente] = useState<string | null>(null);
  const [estadoInicial, setEstadoInicial] = useState(ESTADO_VACIO);

  useEffect(() => {
    let cancelado = false;
    setCargando(true);
    setErrorCarga(null);
    Promise.all([obtenerEmpresas(), obtenerCompetencias()])
      .then(([emps, comps]) => {
        if (cancelado) return;
        setEmpresas(emps);
        setCompetencias(comps);
      })
      .catch((err: unknown) => {
        if (cancelado) return;
        setErrorCarga(err instanceof Error ? err.message : "No se pudieron cargar los catálogos.");
      })
      .finally(() => {
        if (!cancelado) setCargando(false);
      });
    return () => { cancelado = true; };
  }, [intentoCarga]);

  const estadoActual = useMemo(
    () => serializarEstadoPuesto(empresaId, nombre, descripcion, filas),
    [empresaId, nombre, descripcion, filas]
  );
  const hayCambios = estadoActual !== estadoInicial;
  const visualmenteListo = useMemo(
    () => validarFormularioPuesto(empresaId, nombre, descripcion, filas).valido,
    [empresaId, nombre, descripcion, filas]
  );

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
    setEmpresaId(""); setNombre(""); setDescripcion(""); setFilas([]);
    setFieldErrors({}); setRowErrors({}); setModalExito(null);
    setEstadoInicial(ESTADO_VACIO);
  };

  const handleCambiarFila = (uid: string, campo: "competenciaId" | "puntajeMinimo", valor: string) => {
    setFilas((prev) => prev.map((f) => (f.uid === uid ? { ...f, [campo]: valor } : f)));
    setRowErrors((prev) => (prev[uid]?.[campo] ? { ...prev, [uid]: { ...prev[uid], [campo]: undefined } } : prev));
  };

  const persistirPuesto = async () => {
    setGuardando(true);
    try {
      const creado = await crearPuesto(construirPuestoAltaDTO(empresaId, nombre, descripcion, filas));
      setModalSinCompetencias(false);
      setEstadoInicial(estadoActual);
      setModalExito(creado.nombre);
    } catch (err: unknown) {
      setModalSinCompetencias(false);
      emitirAlertaSonoraSuave();
      const mensaje = err instanceof Error ? err.message : "No se pudo registrar el puesto.";
      if (err instanceof ApiNegocioError && err.codigo === "PUESTO_NOMBRE_DUPLICADO") {
        setFieldErrors((prev) => ({ ...prev, nombre: mensaje }));
      }
      setModalError(mensaje);
    } finally {
      setGuardando(false);
    }
  };

  const handleGuardar = (e: React.FormEvent) => {
    e.preventDefault();
    const res = validarFormularioPuesto(empresaId, nombre, descripcion, filas);
    if (!res.valido) {
      setFieldErrors(res.fieldErrors); setRowErrors(res.rowErrors);
      emitirAlertaSonoraSuave();
      return;
    }
    setFieldErrors({}); setRowErrors({});
    if (filas.length === 0) { setModalSinCompetencias(true); return; }
    void persistirPuesto();
  };

  if (cargando) {
    return (
      <div className="min-h-screen flex flex-col bg-puestos-surface">
        <Navbar activeSection="puestos" onNavigate={(href) => router.push(href)} />
        <main className="mx-auto w-full max-w-[1440px] flex-1 px-4 py-12 flex items-center justify-center">
          <LoadingState variant="card" title="Cargando datos del puesto..." />
        </main>
      </div>
    );
  }

  if (errorCarga) {
    return (
      <div className="min-h-screen flex flex-col bg-puestos-surface">
        <Navbar activeSection="puestos" onNavigate={(href) => router.push(href)} />
        <main className="mx-auto w-full max-w-[900px] flex-1 px-4 py-10 flex flex-col gap-5 animate-view-enter">
          <PageHeader breadcrumbParent={{ label: "Gestor de puestos", onClick: () => router.push("/puestos") }} title="Agregar puesto" subtitle="No se pudieron cargar los datos necesarios." onBack={() => router.push("/puestos")} />
          <Card className="border-[var(--estado-error-fuerte)]">
            <p className="cuerpo-regular text-[var(--estado-error-fuerte)] font-medium">{errorCarga}</p>
            <div className="mt-5 flex justify-end gap-3">
              <Button variant="secondary" onClick={() => router.push("/puestos")}>Volver al gestor</Button>
              <Button variant="primary" onClick={() => setIntentoCarga((n) => n + 1)}>Reintentar</Button>
            </div>
          </Card>
        </main>
      </div>
    );
  }

  return (
    <div className="min-h-screen flex flex-col bg-puestos-surface">
      <Navbar activeSection="puestos" onNavigate={navegarConGuardia} />
      <main className="mx-auto w-full max-w-[1440px] flex-1 px-3 sm:px-4 min-[1280px]:px-6 2xl:px-8 py-5 sm:py-6 animate-view-enter">
        <PageHeader breadcrumbParent={{ label: "Gestor de puestos", onClick: () => navegarConGuardia("/puestos") }} title="Agregar puesto" subtitle="Complete los datos del puesto y defina las competencias requeridas con su puntaje mínimo." onBack={() => navegarConGuardia("/puestos")} />
        <form onSubmit={handleGuardar} noValidate>
          <div className="grid grid-cols-1 min-[920px]:grid-cols-[minmax(320px,0.88fr)_minmax(0,1.45fr)] gap-5 items-stretch">
            <Card className="flex flex-col p-4 min-[1280px]:p-5">
              <h2 className="titulo-h3 text-center text-[var(--texto-primario)] mb-4">Datos del puesto</h2>
              <div className="flex flex-col gap-3.5 flex-1">
                <FormField label="Empresa" htmlFor="puesto-empresa" required error={fieldErrors.empresaId}>
                  <SelectInput id="puesto-empresa" placeholder={empresas.length ? "Seleccione empresa" : "No hay empresas disponibles"} value={empresaId} hasError={Boolean(fieldErrors.empresaId)} disabled={guardando || empresas.length === 0} options={empresas.map((e) => ({ value: String(e.id), label: e.nombre }))} onChange={(e) => { setEmpresaId(e.target.value); setFieldErrors((p) => ({ ...p, empresaId: undefined })); }} />
                </FormField>
                <FormField label="Nombre" htmlFor="puesto-nombre" required error={fieldErrors.nombre}>
                  <TextInput id="puesto-nombre" maxLength={MAX_NOMBRE_PUESTO} placeholder="Escriba el nombre del puesto" value={nombre} disabled={guardando} hasError={Boolean(fieldErrors.nombre)} onChange={(e) => { setNombre(e.target.value); setFieldErrors((p) => ({ ...p, nombre: undefined })); }} />
                </FormField>
                <FormField label="Descripción" htmlFor="puesto-descripcion" required error={fieldErrors.descripcion}>
                  <TextareaInput id="puesto-descripcion" rows={5} maxLength={MAX_DESCRIPCION_PUESTO} placeholder="Escriba la descripción del puesto" value={descripcion} disabled={guardando} hasError={Boolean(fieldErrors.descripcion)} onChange={(e) => { setDescripcion(e.target.value); setFieldErrors((p) => ({ ...p, descripcion: undefined })); }} />
                </FormField>
              </div>
            </Card>
            <PanelCompetenciasPuesto competencias={competencias} filas={filas} rowErrors={rowErrors} disabled={guardando} onAgregar={() => setFilas((p) => [...p, crearFilaCompetencia()])} onCambiar={handleCambiarFila} onEliminar={(uid) => { setFilas((p) => p.filter((f) => f.uid !== uid)); setRowErrors((p) => { const next = { ...p }; delete next[uid]; return next; }); }} />
          </div>
          <div className="mt-6 flex items-center justify-center gap-4">
            <Button variant="secondary" disabled={guardando} onClick={() => navegarConGuardia("/puestos")}>Cancelar</Button>
            <Button type="submit" variant="primary" softDisabled={!visualmenteListo} disabled={guardando}>{guardando ? "Guardando..." : "Guardar puesto"}</Button>
          </div>
        </form>
      </main>
      <ConfirmModal open={modalSinCompetencias} variant="warning" title="Guardar puesto sin competencias" message="El puesto no podrá ser evaluado porque no tiene al menos una competencia asociada y, por lo tanto, no se podrá crear un cuestionario para él. ¿Desea guardarlo de todos modos?" cancelLabel="Volver a editar" confirmLabel="Guardar de todos modos" loading={guardando} onCancel={() => setModalSinCompetencias(false)} onConfirm={() => void persistirPuesto()} />
      <FeedbackModal open={Boolean(modalError)} variant="error" title="No se pudo crear el puesto" message={modalError ?? ""} onClose={() => setModalError(null)} />
      <ConfirmModal open={Boolean(modalExito)} variant="success" title="¡Puesto guardado con éxito!" message={`El puesto "${modalExito}" se ha registrado correctamente en el sistema. ¿Desea cargar otro puesto?`} cancelLabel="Volver" confirmLabel="Cargar otro" onCancel={() => { setModalExito(null); router.push("/puestos"); }} onConfirm={limpiarParaNuevaAlta} />
      <UnsavedChangesModal open={Boolean(destinoPendiente)} onStay={() => setDestinoPendiente(null)} onDiscard={() => { const dest = destinoPendiente || "/puestos"; setDestinoPendiente(null); router.push(dest); }} />
    </div>
  );
}
