"use client";

import { Aviso } from "@/components/Aviso";
import { CartaoComposicao, FotosRegistro } from "@/components/Corpo";
import { GraficoLinha } from "@/components/GraficoLinha";
import { HistoricoRegistros } from "@/components/HistoricoRegistros";
import { Metrica } from "@/components/Metrica";
import { data, mesComAno, numero, sinal } from "@/lib/formato";
import { useDados } from "@/lib/sessao";
import type { Evolucao } from "@/lib/tipos";

export default function MinhaEvolucao() {
  const { dados: e, erro } = useDados<Evolucao>("/paciente/evolucao");
  if (erro) return <Aviso tipo="erro">{erro}</Aviso>;
  if (!e) return <p className="muted" role="status">Carregando…</p>;
  const primeiro = e.registros[0];
  const ultimo = e.registros[e.registros.length - 1];
  const url = (id: number) => `/api/paciente/fotos/${id}`;
  return (
    <>
      <div className="cabecalho-pagina">
        <div>
          <p className="eyebrow">Minha evolução</p>
          <h1>Veja até onde você chegou.</h1>
        </div>
      </div>
      {e.composicaoAtual && <Aviso>{e.composicaoAtual.aviso}</Aviso>}
      {e.registros.length === 0 ? <p className="vazio">Envie seu primeiro registro para acompanhar a evolução.</p> : (
        <>
          <div className="grade-4">
            <Metrica rotulo="Peso atual" valor={`${numero(ultimo?.medidas.peso)} kg`} legenda={e.variacao ? `${sinal(e.variacao.peso)} kg` : undefined} destaque />
            <Metrica rotulo="Cintura" valor={`${numero(ultimo?.medidas.barriga)} cm`} legenda={e.variacao ? `${sinal(e.variacao.barriga)} cm` : undefined} />
            <Metrica rotulo="IMC estimado" valor={numero(e.composicaoAtual?.imc)} legenda={e.composicaoAtual?.classificacaoImc} />
            <Metrica rotulo="Registros" valor={e.registros.length} legenda="últimos 12 meses" />
          </div>
          <section className="cartao">
            <div className="cartao-titulo"><h2>Peso ao longo do tempo</h2></div>
            <GraficoLinha pontos={e.registros.slice(-12).map((r) => ({ rotulo: mesComAno(r.data), valor: Number(r.medidas.peso) }))} unidade="kg" titulo="Seu peso ao longo do tempo" />
          </section>
          <div className="grade-2">
            <section className="cartao"><div className="cartao-titulo"><h2>Registro inicial · {data(primeiro?.data)}</h2></div><FotosRegistro fotos={primeiro?.fotos ?? []} urlFoto={url} /></section>
            <section className="cartao"><div className="cartao-titulo"><h2>Mais recente · {data(ultimo?.data)}</h2></div><FotosRegistro fotos={ultimo?.fotos ?? []} urlFoto={url} /></section>
          </div>
          <section className="cartao"><div className="cartao-titulo"><h2>Indicadores corporais</h2></div><CartaoComposicao composicao={e.composicaoAtual} /></section>
          <section className="cartao"><div className="cartao-titulo"><h2>Todos os seus registros</h2></div><HistoricoRegistros registros={e.registros} /></section>
        </>
      )}
    </>
  );
}
