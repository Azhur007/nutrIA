"use client";

import { useRouter } from "next/navigation";
import { useState } from "react";
import { Aviso } from "@/components/Aviso";
import { api, ApiError } from "@/lib/api";
import { data } from "@/lib/formato";
import { decimal } from "@/lib/validacao";

const ETAPAS = [
  { chave: "dataNasc", pergunta: "Qual é a sua data de nascimento?", tipo: "date" },
  { chave: "altura", pergunta: "Qual é a sua altura, em metros? (ex.: 1,65)", tipo: "text" },
  { chave: "peso", pergunta: "Quanto você pesa hoje, em kg? (ex.: 72,4)", tipo: "text" },
  { chave: "rotina", pergunta: "Como é a sua rotina? Trabalho, treinos, horários…", tipo: "text" },
  { chave: "restricaoAlimentar", pergunta: "Tem alguma restrição ou aversão alimentar?", tipo: "text" },
  { chave: "objetivo", pergunta: "Qual é o seu objetivo?", tipo: "objetivo" },
] as const;

export default function PrimeirosPassos() {
  const router = useRouter();
  const [etapa, setEtapa] = useState(0);
  const [respostas, setRespostas] = useState<Record<string, string>>({});
  const [atual, setAtual] = useState("");
  const [erro, setErro] = useState<string | null>(null);
  const passo = ETAPAS[etapa];

  async function avancar(valor: string) {
    if (!passo) return;
    setErro(null);
    const novas = { ...respostas, [passo.chave]: valor };
    if (passo.chave === "altura" && (decimal(valor) ?? 0) < 0.5) return setErro("Informe a altura em metros, por exemplo 1,65.");
    if (passo.chave === "peso" && (decimal(valor) ?? 0) < 20) return setErro("Informe o peso em kg, por exemplo 72,4.");
    if (passo.chave === "dataNasc" && !valor) return setErro("Informe a data de nascimento.");
    setRespostas(novas);
    setAtual("");
    if (etapa < ETAPAS.length - 1) return setEtapa(etapa + 1);
    try {
      await api("/paciente/primeiros-passos", { metodo: "PUT", corpo: {
        dataNasc: novas.dataNasc, altura: decimal(novas.altura ?? ""), peso: decimal(novas.peso ?? ""),
        rotina: novas.rotina || null, restricaoAlimentar: novas.restricaoAlimentar || null, objetivo: novas.objetivo,
      } });
      router.replace("/paciente");
    } catch (x) {
      setErro(x instanceof ApiError ? x.message : "Não foi possível salvar suas respostas.");
    }
  }

  return (
    <>
      <div className="cabecalho-pagina"><div><p className="eyebrow">Primeiros passos</p><h1>Seu cuidado começa com você.</h1></div></div>
      <section className="cartao pilha">
        <div className="etapas" role="progressbar" aria-valuemin={1} aria-valuemax={ETAPAS.length} aria-valuenow={etapa + 1} aria-label={`Etapa ${etapa + 1} de ${ETAPAS.length}`}>
          {ETAPAS.map((e, i) => <span key={e.chave} className={i <= etapa ? "feita" : ""} />)}
        </div>
        <div className="chat" aria-live="polite">
          {ETAPAS.slice(0, etapa).map((e) => (
            <div className="chat" key={e.chave}>
              <div className="bolha bolha-nutria">{e.pergunta}</div>
              <div className="bolha bolha-usuario">{(e.tipo === "date" ? data(respostas[e.chave]) : respostas[e.chave]) || "Prefiro não informar"}</div>
            </div>
          ))}
          {passo && <div className="bolha bolha-nutria">{passo.pergunta}</div>}
        </div>
        {erro && <Aviso tipo="erro">{erro}</Aviso>}
        {passo?.tipo === "objetivo" ? (
          <div className="opcoes">
            {["Emagrecimento", "Ganho de massa", "Manutenção"].map((o) => (
              <button key={o} type="button" className="botao botao-secundario" onClick={() => void avancar(o)}>{o}</button>
            ))}
          </div>
        ) : (
          <form className="linha" onSubmit={(e) => { e.preventDefault(); void avancar(atual.trim()); }}>
            <input className="entrada" style={{ flex: 1 }} type={passo?.tipo === "date" ? "date" : "text"} value={atual}
              maxLength={1000} aria-label={passo?.pergunta} onChange={(e) => setAtual(e.target.value)} />
            <button type="submit" className="botao">Enviar</button>
          </form>
        )}
      </section>
    </>
  );
}
