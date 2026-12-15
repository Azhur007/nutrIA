"use client";

import { Aviso } from "@/components/Aviso";
import { ListaRefeicoes } from "@/components/ListaRefeicoes";
import { Metrica } from "@/components/Metrica";
import { data, inteiro } from "@/lib/formato";
import { useDados } from "@/lib/sessao";
import type { Nutricionista, Plano } from "@/lib/tipos";

export default function PlanoAlimentar() {
  const { dados: plano, erro } = useDados<Plano>("/paciente/plano");
  const { dados: nutri } = useDados<Nutricionista>("/paciente/nutricionista");
  return (
    <>
      <div className="cabecalho-pagina">
        <div>
          <p className="eyebrow">Plano alimentar</p>
          <h1>Seu cardápio do dia a dia.</h1>
          <p className="subtitulo">Siga os horários e as porções definidos pela sua nutricionista.</p>
        </div>
        {plano?.aprovado && <span className="selo">Revisado e aprovado em {data(plano.dataAprovacao)}</span>}
      </div>
      {erro && <Aviso tipo="atencao">{erro}</Aviso>}
      {plano && (
        <>
          <div className="grade-3">
            <Metrica rotulo="Meta diária" valor={`${inteiro(plano.caloriaDiaria)} kcal`} destaque />
            <Metrica rotulo="Refeições por dia" valor={plano.refeicoes.length} />
            <Metrica rotulo="Calorias planejadas" valor={`${inteiro(plano.totalCalorias)} kcal`} />
          </div>
          <div className="grade-2">
            <section className="cartao">
              <div className="cartao-titulo"><h2>Refeições</h2></div>
              <ListaRefeicoes refeicoes={plano.refeicoes} />
            </section>
            <div className="pilha">
              {plano.obsProfissional && (
                <section className="cartao"><h2>Orientações</h2><p className="subtitulo">{plano.obsProfissional}</p></section>
              )}
              {nutri && (
                <section className="cartao cartao-destaque">
                  <p className="eyebrow">Profissional responsável</p>
                  <h2>{nutri.nome}</h2>
                  <p className="muted">{nutri.crn}</p>
                </section>
              )}
            </div>
          </div>
        </>
      )}
    </>
  );
}
