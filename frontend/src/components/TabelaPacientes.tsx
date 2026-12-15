"use client";

import { useRouter } from "next/navigation";
import { data, iniciais } from "@/lib/formato";
import type { PacienteItem } from "@/lib/tipos";
import { IconeChevron } from "./Icones";
import { PilulaStatus } from "./Pilula";

export function TabelaPacientes({ pacientes }: { pacientes: PacienteItem[] }) {
  const router = useRouter();
  if (pacientes.length === 0) return <p className="vazio">Nenhum paciente encontrado.</p>;
  return (
    <div className="tabela-rolagem"><table className="tabela">
      <thead>
        <tr>
          <th scope="col">Paciente</th>
          <th scope="col">Objetivo</th>
          <th scope="col">Situação</th>
          <th scope="col">Último registro</th>
          <th scope="col"><span className="sr-only">Abrir</span></th>
        </tr>
      </thead>
      <tbody>
        {pacientes.map((p) => (
          <tr key={p.id} className="clicavel" onClick={() => router.push(`/profissional/pacientes/${p.id}`)}>
            <td>
              <div className="pessoa">
                <span className="avatar">{iniciais(p.nome)}</span>
                <div>
                  <div><strong>{p.nome}</strong></div>
                  <div className="muted">{p.email}</div>
                </div>
              </div>
            </td>
            <td>{p.objetivo ?? "—"}</td>
            <td><PilulaStatus status={p.status} /></td>
            <td>{data(p.ultimoRegistro)}</td>
            <td>
              <a href={`/profissional/pacientes/${p.id}`} aria-label={`Abrir avaliação de ${p.nome}`}
                onClick={(e) => { e.preventDefault(); router.push(`/profissional/pacientes/${p.id}`); }}>
                <IconeChevron />
              </a>
            </td>
          </tr>
        ))}
      </tbody>
    </table></div>
  );
}
