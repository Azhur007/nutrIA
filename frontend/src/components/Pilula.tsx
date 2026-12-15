import { STATUS_PACIENTE } from "@/lib/formato";

export function PilulaStatus({ status }: { status: string }) {
  const info = STATUS_PACIENTE[status] ?? { rotulo: status, classe: "pilula-aguardando" };
  return <span className={`pilula ${info.classe}`}>{info.rotulo}</span>;
}

export function PilulaAtiva({ ativo }: { ativo: boolean }) {
  return <span className={`pilula ${ativo ? "pilula-ativa" : "pilula-inativa"}`}>{ativo ? "Ativa" : "Inativa"}</span>;
}
