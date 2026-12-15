"use client";

import { useState, type FormEvent } from "react";
import { api, ApiError } from "@/lib/api";
import { emailValido } from "@/lib/validacao";
import { Aviso } from "./Aviso";
import { Campo } from "./Campo";

export function FormularioRecuperar() {
  const [email, setEmail] = useState("");
  const [erro, setErro] = useState<string | null>(null);
  const [mensagem, setMensagem] = useState<string | null>(null);
  const [enviando, setEnviando] = useState(false);

  async function enviar(e: FormEvent) {
    e.preventDefault();
    setErro(null);
    if (!emailValido(email)) {
      setErro("Informe um e-mail válido.");
      return;
    }
    setEnviando(true);
    try {
      const r = await api<{ mensagem: string }>("/auth/recuperar-senha", { metodo: "POST", corpo: { email: email.trim() } });
      setMensagem(r.mensagem);
    } catch (falha) {
      setErro(falha instanceof ApiError ? falha.message : "Não foi possível enviar. Tente novamente.");
    } finally {
      setEnviando(false);
    }
  }

  if (mensagem) return <Aviso>{mensagem}</Aviso>;
  return (
    <form className="pilha" onSubmit={enviar} noValidate>
      {erro && <Aviso tipo="erro">{erro}</Aviso>}
      <Campo rotulo="E-mail cadastrado" type="email" autoComplete="email" value={email} maxLength={254}
        onChange={(e) => setEmail(e.target.value)} placeholder="seu@email.com" />
      <button type="submit" className="botao botao-largo" disabled={enviando}>
        {enviando ? "Enviando…" : "Solicitar recuperação"}
      </button>
    </form>
  );
}
