"use client";

import Link from "next/link";
import { useState } from "react";
import { Aviso } from "@/components/Aviso";
import { GraficoLinha } from "@/components/GraficoLinha";
import { IconeSeta } from "@/components/Icones";
import { Metrica } from "@/components/Metrica";
import { horario, inteiro, mes, nomeRefeicao, numero, sinal } from "@/lib/formato";
import { useDados } from "@/lib/sessao";
import type { HomePaciente } from "@/lib/tipos";

export default function HomePacientePagina() {
  const { dados: h, erro } = useDados<HomePaciente>("/paciente/home");
  const [aba, setAba] = useState(0);
  if (erro) return <Aviso tipo="erro">{erro}</Aviso>;
  if (!h) return <p className="muted" role="status">Carregando…</p>;
  const refeicao = h.plano?.refeicoes[aba];

  return (
    <>
      <div className="cabecalho-pagina">
        <div>
          <p className="eyebrow">Cada passo conta</p>
          <h1>Olá, {h.nome}. Vamos juntos?</h1>
          <p className="subtitulo">Aqui está um resumo da sua jornada e do seu plano para hoje.</p>
        </div>
      </div>
      {!h.onboardingCompleto && (
        <Aviso tipo="atencao">
          Complete seus primeiros passos para a nutricionista conhecer você melhor. <Link href="/paciente/primeiros-passos">Começar agora</Link>
        </Aviso>
      )}
      <section className="banner">
        <div>
          <h2>{h.planoAprovado ? "Seu plano alimentar está pronto." : "Seu plano está sendo preparado."}</h2>
          <p>{h.planoAprovado ? "Revisado e aprovado pela sua nutricionista." : "Você será avisado assim que a nutricionista aprovar."}</p>
        </div>
        {h.planoAprovado && <Link className="botao" href="/paciente/plano">Ver meu plano alimentar <IconeSeta tamanho={18} /></Link>}
      </section>
      <div className="grade-2">
        <section className="cartao">
          <div className="cartao-titulo"><h2>Sua jornada até aqui</h2><span className="muted">Peso (kg)</span></div>
          <div className="linha">
            <span className="numero-grande">{numero(h.pesoAtual)} kg</span>
            {h.variacaoPeso !== null && <span className="selo">{sinal(h.variacaoPeso)} kg desde o início</span>}
          </div>
          <GraficoLinha pontos={h.registros.slice(-6).map((r) => ({ rotulo: mes(r.data), valor: Number(r.medidas.peso) }))} unidade="kg" titulo="Seu peso nos últimos meses" altura={180} />
        </section>
        <div className="pilha">
          <div className="grade-3">
            <Metrica rotulo="Meta diária" valor={h.metaCalorias ? `${inteiro(h.metaCalorias)}` : "—"} legenda="kcal" destaque />
            <Metrica rotulo="Refeições" valor={h.refeicoes || "—"} legenda="por dia" />
            <Metrica rotulo="Registro mensal" valor={h.registroDoMesEnviado ? "Enviado" : "Pendente"} legenda="fotos e medidas" />
          </div>
          {!h.registroDoMesEnviado && (
            <section className="cartao cartao-destaque">
              <h2>Vamos registrar seu próximo passo?</h2>
              <p className="subtitulo">Envie suas fotos e medidas deste mês para acompanhar sua evolução.</p>
              <div className="pilha"><span /><Link className="botao" href="/paciente/registro">Enviar registro do mês</Link></div>
            </section>
          )}
        </div>
      </div>
      {h.plano && (
        <section className="cartao">
          <div className="cartao-titulo"><h2>O que tem no seu prato hoje?</h2></div>
          <div className="abas" role="tablist" aria-label="Refeições do dia">
            {h.plano.refeicoes.map((r, i) => (
              <button type="button" role="tab" key={r.id} className="aba" aria-selected={aba === i} onClick={() => setAba(i)}>
                {nomeRefeicao(r.horario)} · {horario(r.horario)}
              </button>
            ))}
          </div>
          {refeicao && (
            <ul className="itens">
              {refeicao.itens.map((i) => <li key={i.alimentoId}><span>{i.alimento}</span><span className="muted">{inteiro(i.caloriaPorcao)} kcal</span></li>)}
            </ul>
          )}
        </section>
      )}
    </>
  );
}
