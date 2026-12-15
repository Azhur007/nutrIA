"use client";

import { Aviso } from "@/components/Aviso";
import { iniciais, data } from "@/lib/formato";
import { useDados } from "@/lib/sessao";
import type { Nutricionista } from "@/lib/tipos";

export default function MeuNutricionista() {
  const { dados: n, erro } = useDados<Nutricionista>("/paciente/nutricionista");
  if (erro) return <Aviso tipo="atencao">{erro}</Aviso>;
  if (!n) return <p className="muted" role="status">Carregando…</p>;
  return (
    <>
      <div className="cabecalho-pagina"><div><p className="eyebrow">Meu nutricionista</p><h1>Quem cuida de você.</h1></div></div>
      <section className="cartao pessoa">
        <span className="avatar avatar-grande">{iniciais(n.nome)}</span>
        <div><h2>{n.nome}</h2><p className="muted">{n.crn} · {n.email} · {n.telefone}</p></div>
      </section>
      <section className="cartao">
        <div className="cartao-titulo"><h2>Seu acompanhamento</h2></div>
        <ul className="itens">
          <li><span>Plano alimentar</span><span className="muted">{n.planoAprovado ? `Revisado e aprovado em ${data(n.dataAprovacao)}` : "Em revisão"}</span></li>
          <li><span>Restrições registradas</span><span className="muted">{n.restricaoAlimentar ?? "Nenhuma"}</span></li>
          <li><span>Último registro corporal</span><span className="muted">{data(n.ultimoRegistro)}</span></li>
        </ul>
      </section>
    </>
  );
}
