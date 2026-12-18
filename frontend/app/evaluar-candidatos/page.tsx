import { RequiereConsultor } from "@/features/auth/RequiereConsultor";
import { EvaluarCandidatosWizard } from "@/features/evaluar-candidatos/EvaluarCandidatosWizard";

export default function EvaluarCandidatosPage() {
  return (
    <RequiereConsultor>
      <EvaluarCandidatosWizard />
    </RequiereConsultor>
  );
}
