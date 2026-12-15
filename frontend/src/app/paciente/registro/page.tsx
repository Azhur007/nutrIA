"use client";

import Link from "next/link";
import { useState, type FormEvent } from "react";
import { Aviso } from "@/components/Aviso";
import { Campo } from "@/components/Campo";
import { api, ApiError } from "@/lib/api";
import { useDados } from "@/lib/sessao";
import type { Evolucao } from "@/lib/tipos";
import { decimal } from "@/lib/validacao";

const CAMPOS = [
  ["peso", "Peso (kg)", "72,4"],
  ["altura", "Altura (m)", "1,65"],
  ["barriga", "Barriga / cintura (cm)", "84"],
  ["tronco", "Tronco (cm)", "96"],
  ["braco", "Braço (cm)", "29,5"],
  ["anteBraco", "Antebraço (cm)", "25"],
  ["coxa", "Coxa (cm)", "58"],
  ["panturrilha", "Panturrilha (cm)", "36"],
] as const;

const FOTOS = [["fotoFrente", "Frente"], ["fotoLateral", "Lateral"], ["fotoCostas", "Costas"]] as const;
const FAIXAS: Record<string, [number, number]> = {
  peso: [20, 400], altura: [0.5, 2.6], barriga: [20, 300], tronco: [20, 300],
  braco: [5, 150], anteBraco: [5, 100], coxa: [10, 200], panturrilha: [10, 150],
};

export default function RegistroPaciente() {
  const { dados: evolucao, recarregar } = useDados<Evolucao>("/paciente/evolucao");
  const [valores, setValores] = useState<Record<string, string>>({});
  const [arquivos, setArquivos] = useState<Record<string, File | null>>({});
  const [autorizacao, setAutorizacao] = useState(false);
  const [erro, setErro] = useState<string | null>(null);
  const [sucesso, setSucesso] = useState(false);
  const [enviando, setEnviando] = useState(false);

  async function enviar(e: FormEvent) {
    e.preventDefault();
    setErro(null);
    const form = new FormData();
    for (const [chave, rotulo] of CAMPOS) {
      const v = decimal(valores[chave] ?? "");
      const faixa = FAIXAS[chave];
      if (v === null || !faixa || v < faixa[0] || v > faixa[1]) return setErro(`Confira o campo "${rotulo}".`);
      form.append(chave, String(v));
    }
    const enviadas = FOTOS.filter(([c]) => arquivos[c]);
    if (enviadas.length > 0) {
      if (enviadas.length !== 3) return setErro("Envie as três fotos (frente, lateral e costas) ou nenhuma.");
      if (!autorizacao) return setErro("Autorize o uso das fotos para o acompanhamento.");
      for (const [chave, rotulo] of FOTOS) {
        const arq = arquivos[chave];
        if (!arq) continue;
        if (!["image/jpeg", "image/png"].includes(arq.type)) return setErro(`A foto "${rotulo}" deve ser JPG ou PNG.`);
        if (arq.size > 10 * 1024 * 1024) return setErro(`A foto "${rotulo}" passa de 10 MB.`);
        form.append(chave, arq);
      }
      form.append("autorizacao", "true");
    }
    setEnviando(true);
    try {
      await api("/paciente/registros", { metodo: "POST", formulario: form });
      setSucesso(true);
      recarregar();
    } catch (falha) {
      setErro(falha instanceof ApiError ? falha.message : "Não foi possível enviar o registro.");
    } finally {
      setEnviando(false);
    }
  }

  if (sucesso) {
    return (
      <div className="pilha">
        <Aviso>Registro enviado. Sua nutricionista já pode acompanhar sua evolução.</Aviso>
        <Link className="botao" href="/paciente/evolucao">Ver minha evolução</Link>
      </div>
    );
  }
  return (
    <>
      <div className="cabecalho-pagina">
        <div>
          <p className="eyebrow">Fotos e medidas</p>
          <h1>Registre seu próximo passo.</h1>
          <p className="subtitulo">Um registro por mês, em dois passos simples.</p>
        </div>
      </div>
      {evolucao?.registroDoMesEnviado ? (
        <Aviso>Você já enviou o registro deste mês. O próximo poderá ser enviado no mês que vem.</Aviso>
      ) : (
        <form className="pilha" onSubmit={(e) => void enviar(e)} noValidate>
          {erro && <Aviso tipo="erro">{erro}</Aviso>}
          <section className="cartao pilha">
            <h2>Passo 01 · Fotos (opcional)</h2>
            <p className="muted">Frente, lateral e costas. JPG ou PNG de até 10 MB cada.</p>
            <div className="grade-3">
              {FOTOS.map(([chave, rotulo]) => (
                <div className="campo" key={chave}>
                  <label htmlFor={chave}>{rotulo}</label>
                  <input id={chave} className="entrada" type="file" accept="image/jpeg,image/png"
                    onChange={(e) => setArquivos((a) => ({ ...a, [chave]: e.target.files?.[0] ?? null }))} />
                </div>
              ))}
            </div>
            <label className="checkbox">
              <input type="checkbox" checked={autorizacao} onChange={(e) => setAutorizacao(e.target.checked)} />
              <span>Autorizo o uso das minhas fotos para o acompanhamento nutricional.</span>
            </label>
          </section>
          <section className="cartao pilha">
            <h2>Passo 02 · Medidas</h2>
            <p className="muted">Use uma fita métrica, sem apertar. Pesquise “como medir” nos vídeos de orientação.</p>
            <div className="grade-4">
              {CAMPOS.map(([chave, rotulo, exemplo]) => (
                <Campo key={chave} rotulo={rotulo} required inputMode="decimal" placeholder={exemplo}
                  value={valores[chave] ?? ""} onChange={(e) => setValores((v) => ({ ...v, [chave]: e.target.value }))} />
              ))}
            </div>
          </section>
          <button type="submit" className="botao" disabled={enviando}>{enviando ? "Enviando…" : "Enviar meu registro"}</button>
        </form>
      )}
    </>
  );
}
