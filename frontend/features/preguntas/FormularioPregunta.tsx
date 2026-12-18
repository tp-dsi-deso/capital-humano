"use client";

import React, { useEffect, useMemo, useRef, useState } from "react";
import { useRouter } from "next/navigation";
import {
  Button,
  Card,
  ConfirmModal,
  DragGripIcon,
  FeedbackModal,
  FormField,
  LoadingState,
  Navbar,
  PageHeader,
  PlusIcon,
  SelectInput,
  TextareaInput,
  TextInput,
  Tooltip,
  TrashIcon,
  UnsavedChangesModal,
} from "@/components/ui";
import { ApiNegocioError } from "@/lib/apiClient";
import { emitirAlertaSonoraSuave } from "@/lib/soundAlert";
import {
  crearPregunta,
  generarPreguntaIA,
  modificarPregunta,
  obtenerCompetencias,
  obtenerDetallePregunta,
  obtenerFactoresPorCompetencia,
} from "@/services/preguntaService";
import type {
  CompetenciaCatalogoDTO,
  FactorCatalogoDTO,
  MotivoFalloPregunta,
} from "@/types/pregunta";

interface OpcionFormRow {
  uid: string;
  descripcion: string;
  ponderacion: string;
  /** True cuando la ponderación fue sugerida automáticamente con los puntos restantes */
  isSuggestedWeight?: boolean;
}

export interface FormularioPreguntaProps {
  mode: "alta" | "modificar";
  /** Requerido en modo "modificar" */
  preguntaId?: number;
  /** Preselección opcional al abrir alta desde Evaluar candidatos */
  initialCompetenciaId?: number | null;
  initialFactorId?: number | null;
}

const CODIGOS_DUPLICADO: ReadonlySet<string> = new Set<MotivoFalloPregunta>([
  "NOMBRE_DUPLICADO",
  "ENUNCIADO_DUPLICADO",
  "NOMBRE_Y_ENUNCIADO_DUPLICADOS",
]);

let uidCounter = 1;
function createRow(
  descripcion = "",
  ponderacion = "",
  isSuggestedWeight = false,
): OpcionFormRow {
  uidCounter += 1;
  return {
    uid: `op-${Date.now()}-${uidCounter}`,
    descripcion,
    ponderacion,
    isSuggestedWeight,
  };
}

function normalizarTextoOpcion(texto: string): string {
  return texto.trim().toLowerCase().replace(/\s+/g, " ");
}

function serializeFormState(params: {
  competenciaId: string;
  factorId: string;
  nombre: string;
  enunciado: string;
  descripcion: string;
  opciones: OpcionFormRow[];
}): string {
  return JSON.stringify({
    competenciaId: params.competenciaId,
    factorId: params.factorId,
    nombre: params.nombre,
    enunciado: params.enunciado,
    descripcion: params.descripcion,
    opciones: params.opciones.map((o) => ({
      d: o.descripcion,
      p: o.ponderacion,
    })),
  });
}

export function FormularioPregunta({
  mode,
  preguntaId,
  initialCompetenciaId = null,
  initialFactorId = null,
}: FormularioPreguntaProps) {
  const router = useRouter();
  const isAlta = mode === "alta";

  // Catálogos para combos en cascada
  const [competencias, setCompetencias] = useState<CompetenciaCatalogoDTO[]>(
    [],
  );
  const [factores, setFactores] = useState<FactorCatalogoDTO[]>([]);
  const [cargandoInicial, setCargandoInicial] = useState(!isAlta);
  const [errorCargaInicial, setErrorCargaInicial] = useState<string | null>(
    null,
  );

  // Campos del formulario
  const [competenciaId, setCompetenciaId] = useState<string>(
    initialCompetenciaId ? String(initialCompetenciaId) : "",
  );
  const [factorId, setFactorId] = useState<string>(
    initialFactorId ? String(initialFactorId) : "",
  );
  const [nombreCompetenciaReadonly, setNombreCompetenciaReadonly] =
    useState("");
  const [nombreFactorReadonly, setNombreFactorReadonly] = useState("");

  const [nombre, setNombre] = useState("");
  const [enunciado, setEnunciado] = useState("");
  const [descripcion, setDescripcion] = useState("");
  const [opciones, setOpciones] = useState<OpcionFormRow[]>(() => [
    createRow(),
  ]);

  const [initialSnapshot, setInitialSnapshot] = useState<string>(() =>
    isAlta
      ? serializeFormState({
          competenciaId: initialCompetenciaId
            ? String(initialCompetenciaId)
            : "",
          factorId: initialFactorId ? String(initialFactorId) : "",
          nombre: "",
          enunciado: "",
          descripcion: "",
          opciones: [{ uid: "", descripcion: "", ponderacion: "" }],
        })
      : "",
  );

  // Estados de interacción
  const [guardando, setGuardando] = useState(false);
  const [generandoIA, setGenerandoIA] = useState(false);
  const [avisoIA, setAvisoIA] = useState<string | null>(null);
  const [dragIndex, setDragIndex] = useState<number | null>(null);
  const [dragOverIndex, setDragOverIndex] = useState<number | null>(null);

  // Errores de validación
  const [fieldErrors, setFieldErrors] = useState<{
    competencia?: boolean;
    factor?: boolean;
    nombre?: string;
    enunciado?: string;
    descripcion?: string;
  }>({});
  const [optionRowErrors, setOptionRowErrors] = useState<
    Record<string, { descripcion?: boolean; ponderacion?: boolean }>
  >({});
  const [errorCantidadOpciones, setErrorCantidadOpciones] = useState<
    string | null
  >(null);
  const [errorPonderaciones, setErrorPonderaciones] = useState<string | null>(
    null,
  );

  // Modales
  const [modalDuplicado, setModalDuplicado] = useState<{
    open: boolean;
    message: string;
    motivo?: MotivoFalloPregunta;
  }>({ open: false, message: "" });
  const [modalAltaExitosa, setModalAltaExitosa] = useState<string | null>(null);
  const [modalModifExitosa, setModalModifExitosa] = useState(false);
  const [modalDescartar, setModalDescartar] = useState(false);
  const [pendingHref, setPendingHref] = useState<string | null>(null);
  const [modalConfirmarIA, setModalConfirmarIA] = useState(false);
  const [modalErrorGeneral, setModalErrorGeneral] = useState<{
    mensaje: string;
    detalles?: string[];
  } | null>(null);

  // Refs para focalizar primer campo incompleto / duplicado
  const competenciaRef = useRef<HTMLSelectElement | null>(null);
  const factorRef = useRef<HTMLSelectElement | null>(null);
  const nombreRef = useRef<HTMLInputElement | null>(null);
  const enunciadoRef = useRef<HTMLTextAreaElement | null>(null);
  const iaRequestIdRef = useRef(0);

  useEffect(() => {
    const ref = iaRequestIdRef;
    return () => {
      ref.current += 1;
    };
  }, []);

  useEffect(() => {
    let active = true;

    async function init() {
      if (isAlta) {
        try {
          const comps = await obtenerCompetencias();
          if (!active) return;
          setCompetencias(comps);

          if (initialCompetenciaId) {
            const facts =
              await obtenerFactoresPorCompetencia(initialCompetenciaId);
            if (!active) return;
            setFactores(facts);
          }
        } catch (err) {
          if (active) {
            setModalErrorGeneral({
              mensaje:
                err instanceof Error
                  ? err.message
                  : "No se pudieron cargar las competencias.",
            });
          }
        }
      } else {
        if (!preguntaId || Number.isNaN(preguntaId)) {
          setErrorCargaInicial("Identificador de pregunta inválido.");
          setCargandoInicial(false);
          return;
        }
        try {
          const detalle = await obtenerDetallePregunta(preguntaId);
          if (!active) return;

          if (!detalle.editable) {
            setErrorCargaInicial(
              "La pregunta seleccionada se encuentra en uso o posee historial en evaluaciones y no puede ser modificada.",
            );
            setCargandoInicial(false);
            return;
          }

          const rows =
            detalle.opciones.length > 0
              ? [...detalle.opciones]
                  .sort((a, b) => a.orden - b.orden)
                  .map((o) => createRow(o.descripcion, String(o.ponderacion)))
              : [createRow()];

          setCompetenciaId(String(detalle.competenciaId));
          setFactorId(String(detalle.factorId));
          setNombreCompetenciaReadonly(detalle.nombreCompetencia);
          setNombreFactorReadonly(detalle.nombreFactor);
          setNombre(detalle.nombrePregunta);
          setEnunciado(detalle.enunciado);
          setDescripcion(detalle.descripcion ?? "");
          setOpciones(rows);

          setInitialSnapshot(
            serializeFormState({
              competenciaId: String(detalle.competenciaId),
              factorId: String(detalle.factorId),
              nombre: detalle.nombrePregunta,
              enunciado: detalle.enunciado,
              descripcion: detalle.descripcion ?? "",
              opciones: rows,
            }),
          );
        } catch (err) {
          if (active) {
            setErrorCargaInicial(
              err instanceof Error
                ? err.message
                : "No se pudo cargar la pregunta solicitada.",
            );
          }
        } finally {
          if (active) setCargandoInicial(false);
        }
      }
    }

    init();
    return () => {
      active = false;
    };
  }, [isAlta, preguntaId, initialCompetenciaId, initialFactorId]);

  const currentSnapshot = useMemo(
    () =>
      serializeFormState({
        competenciaId,
        factorId,
        nombre,
        enunciado,
        descripcion,
        opciones,
      }),
    [competenciaId, factorId, nombre, enunciado, descripcion, opciones],
  );

  const isDirty =
    Boolean(initialSnapshot) && currentSnapshot !== initialSnapshot;

  useEffect(() => {
    if (!isDirty) return;
    const handleBeforeUnload = (e: BeforeUnloadEvent) => {
      e.preventDefault();
      e.returnValue = "";
    };
    window.addEventListener("beforeunload", handleBeforeUnload);
    return () => window.removeEventListener("beforeunload", handleBeforeUnload);
  }, [isDirty]);

  const totalPonderacion = useMemo(
    () =>
      opciones.reduce((acc, row) => {
        const val = row.ponderacion.trim() === "" ? 0 : Number(row.ponderacion);
        return acc + (Number.isNaN(val) ? 0 : val);
      }, 0),
    [opciones],
  );

  const duplicateOptionUids = useMemo(() => {
    const groups = new Map<string, string[]>();
    for (const row of opciones) {
      const key = normalizarTextoOpcion(row.descripcion);
      if (!key) continue;
      const list = groups.get(key) ?? [];
      list.push(row.uid);
      groups.set(key, list);
    }

    const dupSet = new Set<string>();
    for (const uids of groups.values()) {
      if (uids.length >= 2) {
        uids.forEach((uid) => dupSet.add(uid));
      }
    }
    return dupSet;
  }, [opciones]);

  const hayOpcionesDuplicadas = duplicateOptionUids.size > 0;

  const formularioVisualmenteListo = useMemo(() => {
    if (!competenciaId || !factorId) return false;
    if (!nombre.trim() || !enunciado.trim()) return false;
    if (opciones.length < 2) return false;
    if (hayOpcionesDuplicadas) return false;
    if (
      opciones.some(
        (o) => o.descripcion.trim() === "" || o.ponderacion.trim() === "",
      )
    ) {
      return false;
    }
    return totalPonderacion === 10;
  }, [
    competenciaId,
    factorId,
    nombre,
    enunciado,
    opciones,
    hayOpcionesDuplicadas,
    totalPonderacion,
  ]);

  const handleCompetenciaChange = async (newCompId: string) => {
    setCompetenciaId(newCompId);
    setFactorId("");
    setFieldErrors((prev) => ({
      ...prev,
      competencia: false,
      factor: false,
    }));

    if (!newCompId) {
      setFactores([]);
      return;
    }
    try {
      const facts = await obtenerFactoresPorCompetencia(Number(newCompId));
      setFactores(facts);
    } catch (err) {
      setFactores([]);
      setModalErrorGeneral({
        mensaje:
          err instanceof Error
            ? err.message
            : "No se pudieron cargar los factores.",
      });
    }
  };

  const handleFactorChange = (newFactorId: string) => {
    setFactorId(newFactorId);
    setFieldErrors((prev) => ({ ...prev, factor: false }));
  };

  const handleAgregarOpcion = () => {
    setOpciones((prev) => {
      if (prev.length >= 1) {
        const sumaActual = prev.reduce((acc, row) => {
          const val =
            row.ponderacion.trim() === "" ? 0 : Number(row.ponderacion);
          return acc + (Number.isNaN(val) ? 0 : val);
        }, 0);
        const restante = Math.max(0, 10 - sumaActual);
        return [...prev, createRow("", String(restante), true)];
      }
      return [...prev, createRow()];
    });
    setErrorCantidadOpciones(null);
    setErrorPonderaciones(null);
  };

  const handleEliminarOpcion = (uid: string) => {
    setOpciones((prev) => {
      const next = prev.filter((row) => row.uid !== uid);
      return next.length === 0 ? [createRow()] : next;
    });
    setOptionRowErrors((prev) => {
      const copy = { ...prev };
      delete copy[uid];
      return copy;
    });
  };

  const handleOpcionChange = (
    uid: string,
    field: "descripcion" | "ponderacion",
    rawValue: string,
  ) => {
    const value =
      field === "ponderacion"
        ? rawValue.replace(/[^0-9]/g, "").slice(0, 2)
        : rawValue;

    setOpciones((prev) =>
      prev.map((row) =>
        row.uid === uid
          ? {
              ...row,
              [field]: value,
              ...(field === "ponderacion" ? { isSuggestedWeight: false } : {}),
            }
          : row,
      ),
    );

    setOptionRowErrors((prev) => {
      if (!prev[uid]) return prev;
      return {
        ...prev,
        [uid]: { ...prev[uid], [field]: false },
      };
    });

    if (field === "ponderacion") {
      setErrorPonderaciones(null);
    }
  };

  const handleDropOnRow = (targetIdx: number) => {
    if (dragIndex === null || dragIndex === targetIdx) {
      setDragIndex(null);
      setDragOverIndex(null);
      return;
    }

    setOpciones((prev) => {
      const next = [...prev];
      const [moved] = next.splice(dragIndex, 1);
      next.splice(targetIdx, 0, moved);
      return next;
    });
    setDragIndex(null);
    setDragOverIndex(null);
  };

  const validarFormulario = (): boolean => {
    const nextFieldErrors: typeof fieldErrors = {};
    const nextOptionErrors: typeof optionRowErrors = {};
    let firstFocus: HTMLElement | null = null;

    if (isAlta && !competenciaId) {
      nextFieldErrors.competencia = true;
      firstFocus = firstFocus ?? competenciaRef.current;
    }
    if (isAlta && !factorId) {
      nextFieldErrors.factor = true;
      firstFocus = firstFocus ?? factorRef.current;
    }

    const nombreTrim = nombre.trim();
    if (!nombreTrim) {
      nextFieldErrors.nombre = "Ingrese un nombre para la pregunta";
      firstFocus = firstFocus ?? nombreRef.current;
    } else if (nombreTrim.length > 150) {
      nextFieldErrors.nombre = "El nombre no puede superar los 150 caracteres";
      firstFocus = firstFocus ?? nombreRef.current;
    }

    const enunciadoTrim = enunciado.trim();
    if (!enunciadoTrim) {
      nextFieldErrors.enunciado = "Ingrese el enunciado de la pregunta";
      firstFocus = firstFocus ?? enunciadoRef.current;
    } else if (enunciadoTrim.length > 1000) {
      nextFieldErrors.enunciado =
        "El enunciado no puede superar los 1000 caracteres";
      firstFocus = firstFocus ?? enunciadoRef.current;
    }

    if (descripcion.trim().length > 1000) {
      nextFieldErrors.descripcion =
        "La descripción no puede superar los 1000 caracteres";
    }

    let hayErrorEnFilas = false;
    let hayPonderacionInvalida = false;

    opciones.forEach((row) => {
      const err: { descripcion?: boolean; ponderacion?: boolean } = {};
      if (
        !row.descripcion.trim() ||
        row.descripcion.trim().length > 300 ||
        duplicateOptionUids.has(row.uid)
      ) {
        err.descripcion = true;
        hayErrorEnFilas = true;
      }
      if (row.ponderacion.trim() === "") {
        err.ponderacion = true;
        hayErrorEnFilas = true;
      } else {
        const val = Number(row.ponderacion);
        if (!Number.isInteger(val) || val < 0 || val > 10) {
          err.ponderacion = true;
          hayPonderacionInvalida = true;
        }
      }
      if (err.descripcion || err.ponderacion) {
        nextOptionErrors[row.uid] = err;
      }
    });

    let errCant: string | null = null;
    if (opciones.length < 2) {
      errCant =
        "Debe agregar al menos 2 opciones de respuesta con sus respectivas ponderaciones";
    }

    let errPond: string | null = null;
    if (
      opciones.length >= 2 &&
      (hayPonderacionInvalida || totalPonderacion !== 10)
    ) {
      errPond =
        "Las ponderaciones deben ser mayores o iguales a 0 y sumar exactamente 10 puntos";
    }

    setFieldErrors(nextFieldErrors);
    setOptionRowErrors(nextOptionErrors);
    setErrorCantidadOpciones(errCant);
    setErrorPonderaciones(errPond);

    const hayErrores =
      Object.keys(nextFieldErrors).length > 0 ||
      hayErrorEnFilas ||
      hayOpcionesDuplicadas ||
      hayPonderacionInvalida ||
      Boolean(errCant) ||
      Boolean(errPond);

    if (hayErrores) {
      emitirAlertaSonoraSuave();
      firstFocus?.focus();
      return false;
    }

    return true;
  };

  const handleGuardar = async (e: React.FormEvent) => {
    e.preventDefault();
    if (guardando) return;
    if (!validarFormulario()) return;

    const opcionesPayload = opciones.map((o, idx) => ({
      orden: idx + 1,
      descripcion: o.descripcion.trim(),
      ponderacion: Number(o.ponderacion),
    }));

    setGuardando(true);
    try {
      if (isAlta) {
        const creada = await crearPregunta({
          factorId: Number(factorId),
          nombre: nombre.trim(),
          enunciado: enunciado.trim(),
          descripcion: descripcion.trim() ? descripcion.trim() : null,
          opciones: opcionesPayload,
        });
        setInitialSnapshot(currentSnapshot);
        setModalAltaExitosa(creada.nombrePregunta);
      } else if (preguntaId) {
        await modificarPregunta(preguntaId, {
          nombre: nombre.trim(),
          enunciado: enunciado.trim(),
          descripcion: descripcion.trim() ? descripcion.trim() : null,
          opciones: opcionesPayload,
        });
        setInitialSnapshot(currentSnapshot);
        setModalModifExitosa(true);
      }
    } catch (err) {
      emitirAlertaSonoraSuave();
      if (
        err instanceof ApiNegocioError &&
        err.status === 409 &&
        err.codigo &&
        CODIGOS_DUPLICADO.has(err.codigo)
      ) {
        setModalDuplicado({
          open: true,
          message: err.message,
          motivo: err.codigo as MotivoFalloPregunta,
        });
      } else if (err instanceof ApiNegocioError) {
        setModalErrorGeneral({
          mensaje: err.message,
          detalles: err.detalles ?? err.errores,
        });
      } else {
        setModalErrorGeneral({
          mensaje:
            err instanceof Error
              ? err.message
              : "Ocurrió un error inesperado al guardar la pregunta.",
        });
      }
    } finally {
      setGuardando(false);
    }
  };

  const handleCerrarModalDuplicado = () => {
    const motivo = modalDuplicado.motivo;
    setModalDuplicado({ open: false, message: "" });

    if (motivo === "NOMBRE_Y_ENUNCIADO_DUPLICADOS") {
      setFieldErrors((prev) => ({
        ...prev,
        nombre: "Ya existe una pregunta con este nombre en el factor",
        enunciado: "Ya existe una pregunta con este enunciado en el factor",
      }));
      window.setTimeout(() => nombreRef.current?.focus(), 40);
    } else if (motivo === "NOMBRE_DUPLICADO") {
      setFieldErrors((prev) => ({
        ...prev,
        nombre: "Ya existe una pregunta con este nombre en el factor",
      }));
      window.setTimeout(() => nombreRef.current?.focus(), 40);
    } else if (motivo === "ENUNCIADO_DUPLICADO") {
      setFieldErrors((prev) => ({
        ...prev,
        enunciado: "Ya existe una pregunta con este enunciado en el factor",
      }));
      window.setTimeout(() => enunciadoRef.current?.focus(), 40);
    }
  };

  const limpiarFormularioParaNuevaAlta = () => {
    const blankRow = createRow();
    setCompetenciaId("");
    setFactorId("");
    setFactores([]);
    setNombre("");
    setEnunciado("");
    setDescripcion("");
    setOpciones([blankRow]);
    setFieldErrors({});
    setOptionRowErrors({});
    setErrorCantidadOpciones(null);
    setErrorPonderaciones(null);
    setAvisoIA(null);
    setInitialSnapshot(
      serializeFormState({
        competenciaId: "",
        factorId: "",
        nombre: "",
        enunciado: "",
        descripcion: "",
        opciones: [blankRow],
      }),
    );
    setModalAltaExitosa(null);
  };

  const ejecutarGeneracionIA = async () => {
    const requestId = iaRequestIdRef.current + 1;
    iaRequestIdRef.current = requestId;
    setGenerandoIA(true);
    setAvisoIA(null);
    try {
      const propuesta = await generarPreguntaIA({
        competenciaId: Number(competenciaId),
        factorId: Number(factorId),
      });
      if (iaRequestIdRef.current !== requestId) return;
      const rows =
        propuesta.opciones.length > 0
          ? [...propuesta.opciones]
              .sort((a, b) => a.orden - b.orden)
              .map((o) => createRow(o.descripcion, String(o.ponderacion), false))
          : [createRow()];
      setNombre(propuesta.nombre);
      setEnunciado(propuesta.enunciado);
      setDescripcion(propuesta.descripcion ?? "");
      setOpciones(rows);
      setFieldErrors({});
      setOptionRowErrors({});
      setErrorCantidadOpciones(null);
      setErrorPonderaciones(null);
      setModalConfirmarIA(false);
      setAvisoIA("Propuesta generada con IA. Revise los campos antes de guardar.");
    } catch (err) {
      if (iaRequestIdRef.current !== requestId) return;
      setModalConfirmarIA(false);
      emitirAlertaSonoraSuave();
      setModalErrorGeneral({
        mensaje:
          err instanceof Error
            ? err.message
            : "No se pudo generar la pregunta con IA.",
        detalles:
          err instanceof ApiNegocioError ? (err.errores ?? err.detalles) : undefined,
      });
    } finally {
      if (iaRequestIdRef.current === requestId) {
        setGenerandoIA(false);
      }
    }
  };

  const handleSolicitarGenerarIA = () => {
    if (generandoIA || guardando) return;
    if (!competenciaId || !factorId) {
      setFieldErrors((prev) => ({
        ...prev,
        competencia: !competenciaId || prev.competencia,
        factor: !factorId || prev.factor,
      }));
      emitirAlertaSonoraSuave();
      if (!competenciaId) {
        competenciaRef.current?.focus();
      } else {
        factorRef.current?.focus();
      }
      return;
    }
    const tieneContenido = Boolean(
      nombre.trim() ||
        enunciado.trim() ||
        descripcion.trim() ||
        opciones.some((o) => o.descripcion.trim() || o.ponderacion.trim()),
    );
    if (tieneContenido) {
      setModalConfirmarIA(true);
      return;
    }
    void ejecutarGeneracionIA();
  };

  const navegarConGuardia = (destino: string) => {
    if (isDirty) {
      setPendingHref(destino);
      setModalDescartar(true);
    } else {
      router.push(destino);
    }
  };

  const confirmarDescarte = () => {
    const destino = pendingHref || "/preguntas";
    setModalDescartar(false);
    setPendingHref(null);
    router.push(destino);
  };

  if (cargandoInicial) {
    return (
      <div className="min-h-screen flex flex-col bg-preguntas-surface">
        <Navbar
          activeSection="preguntas"
          onNavigate={(href) => router.push(href)}
        />
        <main className="mx-auto w-full max-w-[1440px] flex-1 px-4 py-12 flex items-center justify-center">
          <LoadingState
            variant="card"
            title="Cargando datos de la pregunta..."
          />
        </main>
      </div>
    );
  }

  if (errorCargaInicial) {
    return (
      <div className="min-h-screen flex flex-col bg-preguntas-surface">
        <Navbar
          activeSection="preguntas"
          onNavigate={(href) => router.push(href)}
        />
        <main className="mx-auto w-full max-w-[900px] flex-1 px-4 py-10 flex flex-col gap-5 animate-view-enter">
          <PageHeader
            breadcrumbParent={{
              label: "Gestor de preguntas",
              onClick: () => router.push("/preguntas"),
            }}
            title="Modificar pregunta"
            subtitle="No es posible editar la pregunta seleccionada."
            onBack={() => router.push("/preguntas")}
          />
          <Card className="border-[var(--estado-error-fuerte)]">
            <p className="cuerpo-regular text-[var(--estado-error-fuerte)] font-medium">
              {errorCargaInicial}
            </p>
            <div className="mt-5 flex justify-end">
              <Button
                variant="secondary"
                onClick={() => router.push("/preguntas?refrescar=1")}
              >
                Volver al gestor
              </Button>
            </div>
          </Card>
        </main>
      </div>
    );
  }

  return (
    <div className="min-h-screen flex flex-col bg-preguntas-surface">
      <Navbar
        activeSection="preguntas"
        onNavigate={(href) => navegarConGuardia(href)}
      />

      <main className="mx-auto w-full max-w-[1440px] flex-1 px-3 sm:px-4 min-[1280px]:px-6 2xl:px-8 py-5 sm:py-6 animate-view-enter">
        <PageHeader
          breadcrumbParent={{
            label: "Gestor de preguntas",
            onClick: () => navegarConGuardia("/preguntas"),
          }}
          title={isAlta ? "Agregar pregunta" : "Modificar pregunta"}
          subtitle={
            isAlta
              ? "Complete los datos de la pregunta y configure las opciones de respuesta y sus ponderaciones."
              : "Modifique los datos de la pregunta y ajuste sus opciones de respuesta y ponderaciones."
          }
          onBack={() => navegarConGuardia("/preguntas")}
        />

        <form onSubmit={handleGuardar} noValidate>
          <div className="grid grid-cols-1 min-[920px]:grid-cols-[minmax(320px,0.88fr)_minmax(0,1.45fr)] gap-5 items-stretch">
            {/* Tarjeta izquierda: Datos de la pregunta */}
            <Card className="flex flex-col p-4 min-[1280px]:p-5">
              <h2 className="titulo-h3 text-center text-[var(--texto-primario)] mb-4">
                Datos de la pregunta
              </h2>

              <div className="flex flex-col gap-3.5 flex-1">
                {isAlta ? (
                  <>
                    <FormField
                      label="Competencia"
                      htmlFor="preg-competencia"
                      required
                      error={
                        fieldErrors.competencia
                          ? "Seleccione una competencia"
                          : undefined
                      }
                    >
                      <SelectInput
                        selectRef={competenciaRef}
                        id="preg-competencia"
                        disabled={generandoIA}
                        placeholder="Seleccione competencia"
                        value={competenciaId}
                        hasError={Boolean(fieldErrors.competencia)}
                        options={competencias.map((c) => ({
                          value: String(c.id),
                          label: c.nombre,
                        }))}
                        onChange={(e) =>
                          handleCompetenciaChange(e.target.value)
                        }
                      />
                    </FormField>

                    <FormField
                      label="Factor"
                      htmlFor="preg-factor"
                      required
                      error={
                        fieldErrors.factor ? "Seleccione un factor" : undefined
                      }
                    >
                      <SelectInput
                        selectRef={factorRef}
                        id="preg-factor"
                        disabled={!competenciaId || generandoIA}
                        placeholder={
                          competenciaId
                            ? "Seleccione factor"
                            : "Seleccione primero una competencia"
                        }
                        value={factorId}
                        hasError={Boolean(fieldErrors.factor)}
                        options={factores.map((f) => ({
                          value: String(f.id),
                          label: f.nombre,
                        }))}
                        onChange={(e) => handleFactorChange(e.target.value)}
                      />
                    </FormField>
                  </>
                ) : (
                  <>
                    <FormField label="Competencia" htmlFor="preg-comp-ro">
                      <TextInput
                        id="preg-comp-ro"
                        value={nombreCompetenciaReadonly}
                        disabled
                      />
                    </FormField>

                    <FormField label="Factor" htmlFor="preg-factor-ro">
                      <TextInput
                        id="preg-factor-ro"
                        value={nombreFactorReadonly}
                        disabled
                      />
                    </FormField>
                  </>
                )}

                <FormField
                  label="Nombre de pregunta"
                  htmlFor="preg-nombre"
                  required
                  error={fieldErrors.nombre}
                >
                  <input
                    ref={nombreRef}
                    id="preg-nombre"
                    type="text"
                    maxLength={150}
                    placeholder="Escriba un nombre de pregunta"
                    value={nombre}
                    aria-invalid={Boolean(fieldErrors.nombre) || undefined}
                    onChange={(e) => {
                      setNombre(e.target.value);
                      if (fieldErrors.nombre) {
                        setFieldErrors((p) => ({ ...p, nombre: undefined }));
                      }
                    }}
                    className={[
                      "w-full rounded-[6px] bg-[var(--superficie-primaria)] px-3 py-2 text-[15px] shadow-[var(--sombra-campo)] transition-colors focus:outline-none focus:ring-2",
                      fieldErrors.nombre
                        ? "border-[1.5px] border-[var(--estado-error-fuerte)] text-[var(--estado-error-fuerte)] placeholder:text-[var(--estado-error-fuerte)]/85 focus:ring-[var(--estado-error-fuerte)]/25"
                        : "border border-[var(--borde-medio)] text-[var(--texto-primario)] placeholder:text-[var(--texto-secundario)]/75 focus:border-[var(--brand-primario-fuerte)] focus:ring-[var(--brand-primario-fuerte)]/20",
                    ].join(" ")}
                  />
                </FormField>

                <FormField
                  label="Pregunta"
                  htmlFor="preg-enunciado"
                  required
                  error={fieldErrors.enunciado}
                >
                  <textarea
                    ref={enunciadoRef}
                    id="preg-enunciado"
                    rows={3}
                    maxLength={1000}
                    placeholder="Escriba la pregunta"
                    value={enunciado}
                    aria-invalid={Boolean(fieldErrors.enunciado) || undefined}
                    onChange={(e) => {
                      setEnunciado(e.target.value);
                      if (fieldErrors.enunciado) {
                        setFieldErrors((p) => ({ ...p, enunciado: undefined }));
                      }
                    }}
                    className={[
                      "w-full rounded-[6px] bg-[var(--superficie-primaria)] px-3 py-2 text-[15px] shadow-[var(--sombra-campo)] transition-colors focus:outline-none focus:ring-2 resize-y",
                      fieldErrors.enunciado
                        ? "border-[1.5px] border-[var(--estado-error-fuerte)] text-[var(--estado-error-fuerte)] placeholder:text-[var(--estado-error-fuerte)]/85 focus:ring-[var(--estado-error-fuerte)]/25"
                        : "border border-[var(--borde-medio)] text-[var(--texto-primario)] placeholder:text-[var(--texto-secundario)]/75 focus:border-[var(--brand-primario-fuerte)] focus:ring-[var(--brand-primario-fuerte)]/20",
                    ].join(" ")}
                  />
                </FormField>

                <FormField
                  label="Descripción"
                  htmlFor="preg-descripcion"
                  error={fieldErrors.descripcion}
                >
                  <TextareaInput
                    id="preg-descripcion"
                    rows={3}
                    maxLength={1000}
                    placeholder="Escriba la descripción de la pregunta"
                    value={descripcion}
                    hasError={Boolean(fieldErrors.descripcion)}
                    onChange={(e) => {
                      setDescripcion(e.target.value);
                      if (fieldErrors.descripcion) {
                        setFieldErrors((p) => ({
                          ...p,
                          descripcion: undefined,
                        }));
                      }
                    }}
                  />
                </FormField>
              </div>

              {isAlta && (
                <div className="mt-5 pt-4 border-t border-[var(--brand-primario-fuerte)]/45 flex flex-col gap-2">
                  <div>
                    <Tooltip
                      content="Seleccione competencia y factor para generar"
                      enabled={!competenciaId || !factorId}
                    >
                      <Button
                        variant="primary"
                        softDisabled={!competenciaId || !factorId}
                        disabled={generandoIA || guardando}
                        onClick={handleSolicitarGenerarIA}
                      >
                        {generandoIA ? "Generando con IA..." : "Generar con IA"}
                      </Button>
                    </Tooltip>
                  </div>
                  {avisoIA && (
                    <p
                      role="status"
                      className="leyenda !text-[var(--estado-exito-fuerte)]"
                    >
                      {avisoIA}
                    </p>
                  )}
                </div>
              )}
            </Card>

            {/* Tarjeta derecha: Opciones de respuesta y ponderación */}
            <Card className="flex flex-col p-4 min-[1280px]:p-5 min-h-[520px]">
              <h2 className="titulo-h3 text-center text-[var(--texto-primario)] mb-4">
                Opciones de respuesta y ponderación
              </h2>

              <div className="grid grid-cols-[24px_52px_minmax(0,1fr)_116px_36px] items-center gap-2 sm:gap-3 pb-2.5 text-[15px] font-semibold text-[var(--texto-primario)]">
                <span aria-hidden="true" />
                <span className="text-center whitespace-nowrap">Orden</span>
                <span className="whitespace-nowrap">
                  Opción de respuesta{" "}
                  <span className="text-[var(--estado-error-fuerte)]">*</span>
                </span>
                <span className="whitespace-nowrap">
                  Ponderación{" "}
                  <span className="text-[var(--estado-error-fuerte)]">*</span>
                </span>
                <span aria-hidden="true" />
              </div>

              <div className="flex-1 flex flex-col gap-2.5 overflow-y-auto max-h-[430px] pr-0.5">
                {opciones.map((row, idx) => {
                  const rowErr = optionRowErrors[row.uid];
                  const isDuplicated = duplicateOptionUids.has(row.uid);
                  const isDragging = dragIndex === idx;
                  const isDragOver = dragOverIndex === idx && dragIndex !== idx;

                  return (
                    <div
                      key={row.uid}
                      draggable
                      onDragStart={() => setDragIndex(idx)}
                      onDragOver={(e) => {
                        e.preventDefault();
                        setDragOverIndex(idx);
                      }}
                      onDragLeave={() => setDragOverIndex(null)}
                      onDrop={() => handleDropOnRow(idx)}
                      onDragEnd={() => {
                        setDragIndex(null);
                        setDragOverIndex(null);
                      }}
                      className={[
                        "grid grid-cols-[24px_52px_minmax(0,1fr)_116px_36px] items-center gap-2 sm:gap-3 rounded-[6px] py-1 transition-all",
                        isDragging ? "opacity-50" : "",
                        isDragOver
                          ? "ring-2 ring-[var(--brand-primario-fuerte)] bg-white/80"
                          : "",
                      ].join(" ")}
                    >
                      <Tooltip content="Arrastrar para reordenar">
                        <button
                          type="button"
                          aria-label={`Arrastrar opción ${idx + 1} para reordenar`}
                          className="inline-flex items-center justify-center text-[var(--texto-primario)]/70 hover:text-[var(--brand-primario-fuerte)] cursor-grab active:cursor-grabbing"
                        >
                          <DragGripIcon size={16} />
                        </button>
                      </Tooltip>

                      <span className="text-center font-bold text-[15px] tabular-nums text-[var(--texto-primario)] select-none">
                        {idx + 1}
                      </span>

                      <TextInput
                        aria-label={`Texto de la opción ${idx + 1}`}
                        maxLength={300}
                        placeholder="Escriba la opción"
                        value={row.descripcion}
                        hasError={Boolean(rowErr?.descripcion || isDuplicated)}
                        onChange={(e) =>
                          handleOpcionChange(
                            row.uid,
                            "descripcion",
                            e.target.value,
                          )
                        }
                      />

                      <TextInput
                        aria-label={`Ponderación de la opción ${idx + 1}`}
                        inputMode="numeric"
                        placeholder="Ej: 2..."
                        value={row.ponderacion}
                        hasError={Boolean(rowErr?.ponderacion)}
                        className={
                          row.isSuggestedWeight
                            ? "italic text-[var(--texto-secundario)]"
                            : ""
                        }
                        onFocus={(e) => {
                          if (row.isSuggestedWeight) {
                            e.currentTarget.select();
                          }
                        }}
                        onKeyDown={(e) => {
                          if (["-", "+", "e", "E", ".", ","].includes(e.key)) {
                            e.preventDefault();
                            return;
                          }
                          if (row.isSuggestedWeight && /^[0-9]$/.test(e.key)) {
                            e.preventDefault();
                            handleOpcionChange(row.uid, "ponderacion", e.key);
                          }
                        }}
                        onChange={(e) =>
                          handleOpcionChange(
                            row.uid,
                            "ponderacion",
                            e.target.value,
                          )
                        }
                      />

                      <Tooltip content="Eliminar opción">
                        <button
                          type="button"
                          onClick={() => handleEliminarOpcion(row.uid)}
                          aria-label={`Eliminar opción ${idx + 1}`}
                          className="inline-flex h-9 w-9 items-center justify-center rounded-md text-[var(--estado-error-fuerte)] hover:bg-[var(--estado-error-fuerte)]/10 transition-colors cursor-pointer"
                        >
                          <TrashIcon size={20} />
                        </button>
                      </Tooltip>
                    </div>
                  );
                })}
              </div>

              {(hayOpcionesDuplicadas ||
                errorCantidadOpciones ||
                errorPonderaciones) && (
                <div
                  role="alert"
                  className="mt-3 flex flex-col items-end gap-1 text-right text-[13px] font-medium text-[var(--estado-error-fuerte)]"
                >
                  {hayOpcionesDuplicadas && (
                    <p>
                      Existen opciones de respuesta repetidas. Cada opción debe
                      ser única.
                    </p>
                  )}
                  {errorCantidadOpciones && <p>{errorCantidadOpciones}</p>}
                  {errorPonderaciones && <p>{errorPonderaciones}</p>}
                </div>
              )}

              <div className="mt-4 pt-4 border-t border-[var(--brand-primario-fuerte)]/45 flex flex-wrap items-center justify-between gap-3">
                <Button
                  variant="primary"
                  leftIcon={<PlusIcon size={12} />}
                  onClick={handleAgregarOpcion}
                >
                  Agregar opción
                </Button>

                <div className="text-[15px] font-medium text-[var(--texto-primario)]">
                  <span>TOTAL: </span>
                  <span
                    className={`font-bold tabular-nums ${
                      totalPonderacion === 10
                        ? "text-[var(--estado-exito-fuerte)]"
                        : "text-[var(--estado-error-fuerte)]"
                    }`}
                  >
                    {totalPonderacion} / 10 pts
                  </span>
                </div>
              </div>
            </Card>
          </div>

          <div className="mt-6 flex items-center justify-center gap-4">
            <Button
              variant="secondary"
              disabled={guardando || generandoIA}
              onClick={() => navegarConGuardia("/preguntas")}
            >
              Cancelar
            </Button>
            <Button
              type="submit"
              variant="primary"
              softDisabled={!formularioVisualmenteListo}
              disabled={guardando || generandoIA}
            >
              {guardando
                ? "Guardando..."
                : isAlta
                  ? "Guardar pregunta"
                  : "Guardar cambios"}
            </Button>
          </div>
        </form>
      </main>

      {/* Modal: Error de duplicado */}
      <FeedbackModal
        open={modalDuplicado.open}
        variant="error"
        title={
          isAlta
            ? "No se pudo crear la pregunta"
            : "No se pudo modificar la pregunta"
        }
        message={modalDuplicado.message}
        onClose={handleCerrarModalDuplicado}
      />

      {/* Modal: Alta exitosa */}
      <ConfirmModal
        open={Boolean(modalAltaExitosa)}
        variant="success"
        title="¡Pregunta guardada con éxito!"
        message={`La pregunta "${modalAltaExitosa}" se ha registrado correctamente en el sistema. ¿Desea cargar otra pregunta?`}
        cancelLabel="Volver"
        confirmLabel="Cargar otra"
        onCancel={() => {
          setModalAltaExitosa(null);
          router.push("/preguntas?refrescar=1");
        }}
        onConfirm={limpiarFormularioParaNuevaAlta}
      />

      {/* Modal: Modificación exitosa */}
      <FeedbackModal
        open={modalModifExitosa}
        variant="success"
        title="Pregunta modificada"
        message="La operación ha culminado con éxito."
        onClose={() => {
          setModalModifExitosa(false);
          router.push("/preguntas?refrescar=1");
        }}
      />

      {/* Modal: Confirmar reemplazo al generar con IA */}
      <ConfirmModal
        open={modalConfirmarIA}
        variant="warning"
        title="Reemplazar contenido actual"
        message="Ya ingresó datos en la pregunta o sus opciones. Al generar una propuesta con IA se reemplazará el contenido actual. ¿Desea continuar?"
        cancelLabel="Cancelar"
        confirmLabel="Generar de todos modos"
        loading={generandoIA}
        onCancel={() => setModalConfirmarIA(false)}
        onConfirm={() => void ejecutarGeneracionIA()}
      />

      {/* Modal unificado de descarte de cambios sin guardar */}
      <UnsavedChangesModal
        open={modalDescartar}
        onStay={() => {
          setModalDescartar(false);
          setPendingHref(null);
        }}
        onDiscard={confirmarDescarte}
      />

      {/* Modal genérico para cualquier otro error del backend */}
      <FeedbackModal
        open={Boolean(modalErrorGeneral)}
        variant="error"
        title="No se pudo completar la operación"
        message={
          modalErrorGeneral ? (
            modalErrorGeneral.detalles &&
            modalErrorGeneral.detalles.length > 1 ? (
              <div className="space-y-2">
                <p>{modalErrorGeneral.mensaje}</p>
                <ul className="list-disc pl-5 text-[14px] text-[var(--estado-error-fuerte)]">
                  {modalErrorGeneral.detalles.map((item) => (
                    <li key={item}>{item}</li>
                  ))}
                </ul>
              </div>
            ) : (
              modalErrorGeneral.mensaje
            )
          ) : (
            ""
          )
        }
        onClose={() => setModalErrorGeneral(null)}
      />
    </div>
  );
}
