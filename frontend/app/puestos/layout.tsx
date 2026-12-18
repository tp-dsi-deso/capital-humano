import React from "react";
import { RequiereConsultor } from "@/features/auth/RequiereConsultor";

export default function PuestosLayout({
  children,
}: Readonly<{
  children: React.ReactNode;
}>) {
  return <RequiereConsultor>{children}</RequiereConsultor>;
}
