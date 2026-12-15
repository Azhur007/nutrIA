"use client";

import Link from "next/link";
import { useSearchParams } from "next/navigation";
import { Suspense, useState } from "react";
import { Aviso } from "@/components/Aviso";
import { GraficoLinha } from "@/components/GraficoLinha";
import { HistoricoRegistros } from "@/components/HistoricoRegistros";
import { Metrica } from "@/components/Metrica";
import { idSeguro } from "@/lib/api";
import { mesComAno, numero, sinal } from "@/lib/formato";
import { useDados } from "@/lib/sessao";
import type { PacienteDetalhe, PacienteItem } from "@/lib/tipos";

function ConteudoAcompanhamento() {
  const parametros = useSearchParams();
  const { dados: lista } = useDados<PacienteItem[]>("/profissional/pacientes");
  const [escolhido, setSelecionado] = useState<number | null>(idSeguro(parametros.get("paciente") ?? undefined));
  const padrao = lista ? (lista.find((x) => x.ultimoRegistro) ?? lista[0])?.id ?? null : null;
  const selecionado = escolhido ?? padrao;
  const { dados: p, erro } = useDados<PacienteDetalhe>(selecionado ? `/profissional/pacientes/${selecionado}` : null);

  const registros = p?.registros ?? [];
  const ultimo = registros[registros.length - 1];
  const pontos = registros.slice(-12).map((r) => ({ rotulo: mesComAno(r.data), valor: Number(r.medidas.peso) }));

  return (
    <>
      <div className="cabecalho-pagina">
        <div>
          <p className="eyebrow">Acompanhamento</p>
          <h1>A evolução de cada paciente.</h1>
          <p className="subtitulo">Compare registros mensais e veja o progresso em relação ao objetivo.</p>
        </div>
        <div className="linha">
          <label className="sr-only" htmlFor="seletor-paciente">Paciente</label>
          <select id="seletor-paciente" className="entrada" value={selecionado ?? ""} onChange={(e) => setSelecionado(idSeguro(e.target.value))}>
            <option value="" disabled>Selecione um paciente</option>
            {(lista ?? []).map((x) => <option key={x.id} value={x.id}>{x.nome}</option>)}
          </select>
          {p && <Link className="botao botao-secundario" href={`/profissional/pacientes/${p.id}`}>Ver avaliação</Link>}
        </div>
      </div>
      {erro && <Aviso tipo="erro">{erro}</Aviso>}
      {p && (
        <>
          <p className="muted">Objetivo: <strong>{p.objetivo ?? "—"}</strong></p>
          <div className="grade-4">
            <Metrica rotulo="Peso atual" valor={`${numero(ultimo?.medidas.peso)} kg`} legenda={p.variacao ? `${sinal(p.variacao.peso)} kg desde o início` : "sem variação"} destaque />
            <Metrica rotulo="Barriga (cintura)" valor={`${numero(ultimo?.medidas.barriga)} cm`} legenda={p.variacao ? `${sinal(p.variacao.barriga)} cm desde o início` : "—"} />
            <Metrica rotulo="IMC estimado" valor={numero(p.composicao?.imc)} legenda={p.composicao?.classificacaoImc ?? "—"} />
            <Metrica rotulo="Registros" valor={registros.length} legenda="nos últimos 12 meses" />
          </div>
          <section className="cartao">
            <div className="cartao-titulo"><h2>Evolução do peso</h2><span className="muted">kg por mês</span></div>
            <GraficoLinha pontos={pontos} unidade="kg" titulo={`Evolução do peso de ${p.nome}`} />
          </section>
          <section className="cartao">
            <div className="cartao-titulo"><h2>Histórico de registros</h2></div>
            <HistoricoRegistros registros={registros} />
          </section>
        </>
      )}
    </>
  );
}

export default function Acompanhamento() {
  return (
    <Suspense fallback={<p className="muted">Carregando…</p>}>
      <ConteudoAcompanhamento />
    </Suspense>
  );
}
