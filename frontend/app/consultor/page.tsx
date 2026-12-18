"use client";

import React from "react";
import { RequiereConsultor } from "@/features/auth/RequiereConsultor";
import { PantallaMenuConsultor } from "@/features/menu-consultor/PantallaMenuConsultor";

export default function ConsultorHomePage() {
  return (
    <RequiereConsultor>
      <PantallaMenuConsultor />
    </RequiereConsultor>
  );
}