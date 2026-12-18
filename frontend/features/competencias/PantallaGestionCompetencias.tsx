"use client";

import React, { useState } from "react";
import { useRouter } from "next/navigation";
import {
  Button,
  Card,
  ClearXIcon,
  EditPencilIcon,
  FormField,
  FuncionalidadPendienteModal,
  Navbar,
  PageHeader,
  Pagination,
  PlusIcon,
  SearchIcon,
  SortHeader,
  TextInput,
  Tooltip,
} from "@/components/ui";

const noop = () => {};

/**
 * Pantalla del gestor de competencias (CU 12).
 * Mantiene la estructura visual del gestor de preguntas; la búsqueda permanece
 * pendiente de implementación y redirige al alta de competencias (CU 13 / CU 17).
 */
export function PantallaGestionCompetencias() {
  const router = useRouter();
  const [nombre, setNombre] = useState("");
  const [pageSize, setPageSize] = useState(10);
  const [modalBuscarPendiente, setModalBuscarPendiente] = useState(false);

  const limpiarHabilitado = nombre.trim().length > 0;

  const handleBuscar = (e: React.FormEvent) => {
    e.preventDefault();
    setModalBuscarPendiente(true);
  };

  return (
    <div className="min-h-screen flex flex-col bg-competencias-surface">
      <Navbar
        activeSection="competencias"
        onNavigate={(href) => router.push(href)}
      />

      <main className="mx-auto w-full max-w-[1440px] flex-1 px-3 sm:px-4 min-[1280px]:px-6 2xl:px-8 py-5 sm:py-6 flex flex-col gap-5 animate-view-enter">
        <PageHeader
          title="Gestor de competencias"
          subtitle="Administre, consulte y registre las competencias junto con sus factores de evaluación."
          onBack={() => router.push("/consultor")}
        />

        <Card>
          <form onSubmit={handleBuscar}>
            <div className="flex items-center gap-2.5 mb-4">
              <SearchIcon size={18} className="text-[var(--texto-primario)]" />
              <h2 className="titulo-h3 text-[var(--texto-primario)]">
                Criterios de búsqueda
              </h2>
            </div>

            <div className="flex flex-col md:flex-row md:items-end justify-between gap-4">
              <FormField
                label="Nombre de competencia"
                htmlFor="filtro-comp-nombre"
                className="w-full md:max-w-md"
              >
                <TextInput
                  id="filtro-comp-nombre"
                  placeholder="Ej: Trabajo en equipo..."
                  value={nombre}
                  onChange={(e) => setNombre(e.target.value)}
                />
              </FormField>

              <div className="flex items-center justify-end gap-3">
                <Button type="submit" variant="primary">
                  Buscar
                </Button>
                <Tooltip content="Borra el criterio ingresado">
                  <Button
                    variant="neutral"
                    disabled={!limpiarHabilitado}
                    onClick={() => setNombre("")}
                    leftIcon={<ClearXIcon size={13} />}
                  >
                    Limpiar
                  </Button>
                </Tooltip>
              </div>
            </div>
          </form>
        </Card>

        <Card className="flex flex-col flex-1 min-h-[440px]">
          <div className="flex flex-wrap items-center justify-between gap-3 mb-4">
            <h2 className="titulo-h3 text-[var(--texto-primario)]">
              Resultados de búsqueda
            </h2>

            <div className="flex flex-wrap items-center gap-2.5">
              <Button
                variant="primary"
                leftIcon={<PlusIcon size={12} />}
                onClick={() => router.push("/competencias/alta")}
              >
                Agregar
              </Button>

              <Tooltip content="Primero debe seleccionar una competencia">
                <Button
                  variant="primary"
                  leftIcon={<EditPencilIcon size={16} />}
                  disabled
                >
                  Modificar
                </Button>
              </Tooltip>

              <Tooltip content="Primero debe seleccionar una competencia">
                <Button variant="danger" disabled>
                  Eliminar
                </Button>
              </Tooltip>
            </div>
          </div>

          <div className="overflow-x-auto flex-1 flex flex-col">
            <div className="min-w-[480px] flex-1 flex flex-col">
              <div className="grid grid-cols-[120px_1fr] items-center border-b-2 border-[var(--brand-primario-fuerte)] pb-2.5 px-2">
                <div>
                  <SortHeader label="Código" active={false} direction="asc" onClick={noop} />
                </div>
                <div>
                  <SortHeader label="Competencia" active={false} direction="asc" onClick={noop} />
                </div>
              </div>

              <div className="flex-1 flex items-center justify-center py-16 px-6 text-center">
                <p className="cuerpo-pequeno text-[var(--texto-primario)] max-w-[460px]">
                  Llene algún campo para filtrar la búsqueda o solo presione
                  “Buscar” para ver todos los resultados
                </p>
              </div>
            </div>
          </div>

          <div className="mt-auto pt-2 border-t border-[var(--borde-suave)]">
            <Pagination
              pageSize={pageSize}
              pageSizeOptions={[10, 25, 50]}
              onPageSizeChange={setPageSize}
              totalItems={0}
              currentPage={1}
              onPageChange={noop}
            />
          </div>
        </Card>
      </main>

      <FuncionalidadPendienteModal
        open={modalBuscarPendiente}
        funcionalidad="Buscar competencias"
        onClose={() => setModalBuscarPendiente(false)}
      />
    </div>
  );
}
