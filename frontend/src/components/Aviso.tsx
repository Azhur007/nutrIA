import type { ReactNode } from "react";
import { IconeAlerta, IconeEscudo } from "./Icones";

export function Aviso({ tipo = "info", children }: { tipo?: "info" | "erro" | "atencao"; children: ReactNode }) {
  const classe = tipo === "erro" ? "aviso aviso-erro" : tipo === "atencao" ? "aviso aviso-atencao" : "aviso";
  return (
    <div className={classe} role={tipo === "erro" ? "alert" : undefined}>
      {tipo === "info" ? <IconeEscudo tamanho={18} /> : <IconeAlerta tamanho={18} />}
      <div>{children}</div>
    </div>
  );
}

export const AVISO_IA =
  "Indicadores calculados automaticamente (IMC e relação cintura/altura), apenas para acompanhamento. Não constituem diagnóstico clínico.";
