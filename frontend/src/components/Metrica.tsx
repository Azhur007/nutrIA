import type { ReactNode } from "react";

interface MetricaProps {
  rotulo: string;
  valor: ReactNode;
  legenda?: string;
  rodape?: ReactNode;
  destaque?: boolean;
}

export function Metrica({ rotulo, valor, legenda, rodape, destaque }: MetricaProps) {
  return (
    <div className={`cartao metrica${destaque ? " cartao-destaque" : ""}`}>
      <div className="rotulo">{rotulo}</div>
      <div className={typeof valor === "string" && !/\d/.test(valor) ? "numero-grande texto" : "numero-grande"}>{valor}</div>
      {legenda && <div className="legenda">{legenda}</div>}
      {rodape && <div className="rodape">{rodape}</div>}
    </div>
  );
}
