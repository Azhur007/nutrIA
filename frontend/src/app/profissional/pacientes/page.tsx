"use client";

import { useRouter, useSearchParams } from "next/navigation";
import { Suspense, useEffect, useMemo, useState } from "react";
import { Aviso } from "@/components/Aviso";
import { CadastroPaciente } from "@/components/CadastroPaciente";
import { IconeLupa, IconeMais } from "@/components/Icones";
import { Metrica } from "@/components/Metrica";
import { TabelaPacientes } from "@/components/TabelaPacientes";
import { useDados, useSessao } from "@/lib/sessao";
import type { PacienteItem, StatusPaciente } from "@/lib/tipos";

type Aba = "TODOS" | StatusPaciente;

const ABAS: { id: Aba; rotulo: string }[] = [
  { id: "TODOS", rotulo: "Todos" },
  { id: "AVALIACAO_PENDENTE", rotulo: "Pendentes" },
  { id: "EM_ACOMPANHAMENTO", rotulo: "Em acompanhamento" },
  { id: "AGUARDANDO_ENVIO", rotulo: "Aguardando envio" },
];

function ConteudoPacientes() {
  const { usuario } = useSessao();
  const router = useRouter();
  const parametros = useSearchParams();
  const [busca, setBusca] = useState("");
  const [termo, setTermo] = useState("");
  const [aba, setAba] = useState<Aba>("TODOS");
  const [modal, setModal] = useState(parametros.get("novo") === "1");
  const [sucesso, setSucesso] = useState(false);
  const { dados, erro, recarregar } = useDados<PacienteItem[]>(`/profissional/pacientes?busca=${encodeURIComponent(termo)}`);

  useEffect(() => {
    const t = setTimeout(() => setTermo(busca.trim().slice(0, 100)), 300);
    return () => clearTimeout(t);
  }, [busca]);

  const lista = useMemo(() => (dados ?? []).filter((p) => aba === "TODOS" || p.status === aba), [dados, aba]);
  const contar = (s: StatusPaciente) => (dados ?? []).filter((p) => p.status === s).length;

  function fecharModal() {
    setModal(false);
    if (parametros.get("novo")) router.replace("/profissional/pacientes");
  }

  return (
    <>
      <div className="cabecalho-pagina">
        <div>
          <p className="eyebrow">Meus pacientes</p>
          <h1>Quem você acompanha.</h1>
          <p className="subtitulo">Pesquise, filtre pela situação e abra a avaliação de cada paciente.</p>
        </div>
        <button type="button" className="botao" onClick={() => setModal(true)}><IconeMais tamanho={18} /> Cadastrar paciente</button>
      </div>
      {sucesso && <Aviso>Paciente cadastrado. O convite de primeiro acesso foi enviado por e-mail.</Aviso>}
      {erro && <Aviso tipo="erro">{erro}</Aviso>}
      <div className="grade-4">
        <Metrica rotulo="Total de pacientes" valor={dados?.length ?? "—"} destaque />
        <Metrica rotulo="Em acompanhamento" valor={dados ? contar("EM_ACOMPANHAMENTO") : "—"} />
        <Metrica rotulo="Avaliações pendentes" valor={dados ? contar("AVALIACAO_PENDENTE") : "—"} />
        <Metrica rotulo="Aguardando envio" valor={dados ? contar("AGUARDANDO_ENVIO") : "—"} />
      </div>
      <section className="cartao">
        <div className="abas" role="tablist" aria-label="Filtrar por situação">
          {ABAS.map((a) => (
            <button key={a.id} type="button" role="tab" className="aba" aria-selected={aba === a.id} onClick={() => setAba(a.id)}>
              {a.rotulo}
            </button>
          ))}
        </div>
        <div className="linha" >
          <label className="busca">
            <span className="sr-only">Buscar paciente</span>
            <IconeLupa tamanho={18} />
            <input className="entrada" type="search" placeholder="Buscar por nome ou e-mail" value={busca} maxLength={100}
              onChange={(e) => setBusca(e.target.value)} />
          </label>
        </div>
        <div className="pilha">
          <span />
          {dados ? <TabelaPacientes pacientes={lista} /> : <p className="muted" role="status">Carregando…</p>}
        </div>
      </section>
      <CadastroPaciente aberto={modal} aoFechar={fecharModal} nomeProfissional={usuario.nome}
        aoCadastrar={() => { fecharModal(); setSucesso(true); recarregar(); }} />
    </>
  );
}

export default function MeusPacientes() {
  return (
    <Suspense fallback={<p className="muted">Carregando…</p>}>
      <ConteudoPacientes />
    </Suspense>
  );
}
