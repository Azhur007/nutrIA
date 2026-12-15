"use client";

import Link from "next/link";
import { useRouter } from "next/navigation";
import { useState, type FormEvent } from "react";
import { api, ApiError } from "@/lib/api";
import { INICIO_POR_PERFIL } from "@/lib/sessao";
import type { Perfil, Usuario } from "@/lib/tipos";
import { Aviso } from "./Aviso";
import { Campo, CampoSenha } from "./Campo";
import { IconeSeta } from "./Icones";

const DEMO: Record<Perfil, string> = {
  profissional: "ana.silva@nutria.com.br",
  paciente: "mariana@email.com",
};

export function FormularioLogin({ perfil }: { perfil: Perfil }) {
  const router = useRouter();
  const [email, setEmail] = useState("");
  const [senha, setSenha] = useState("");
  const [erro, setErro] = useState<string | null>(null);
  const [enviando, setEnviando] = useState(false);
  const modoDemo = process.env.NEXT_PUBLIC_MODO_DEMO === "true";

  async function entrar(e: FormEvent) {
    e.preventDefault();
    setErro(null);
    if (!email.trim() || !senha) {
      setErro("Informe e-mail e senha.");
      return;
    }
    setEnviando(true);
    try {
      const usuario = await api<Usuario>("/auth/login", { metodo: "POST", corpo: { email: email.trim(), senha, perfil } });
      router.replace(INICIO_POR_PERFIL[usuario.perfil]);
    } catch (falha) {
      setErro(falha instanceof ApiError ? falha.message : "Não foi possível entrar. Tente novamente.");
      setSenha("");
    } finally {
      setEnviando(false);
    }
  }

  return (
    <form className="pilha" onSubmit={entrar} noValidate>
      {erro && <Aviso tipo="erro">{erro}</Aviso>}
      <Campo rotulo="E-mail" type="email" autoComplete="username" value={email} maxLength={254}
        onChange={(e) => setEmail(e.target.value)} placeholder="seu@email.com" />
      <CampoSenha rotulo="Senha" autoComplete="current-password" value={senha} maxLength={128}
        onChange={(e) => setSenha(e.target.value)} />
      <div className="linha-entre">
        <span />
        <Link href={`/recuperar-senha?area=${perfil}`}>Esqueci minha senha</Link>
      </div>
      <button type="submit" className="botao botao-largo" disabled={enviando}>
        {enviando ? "Entrando…" : "Entrar"} <IconeSeta tamanho={18} />
      </button>
      {modoDemo && (
        <div className="caixa-demo">
          <strong>Acesso para apresentação</strong>
          <p className="muted">{DEMO[perfil]} · Nutria@2026</p>
          <button type="button" className="botao-link" onClick={() => { setEmail(DEMO[perfil]); setSenha("Nutria@2026"); }}>
            Preencher dados de demonstração
          </button>
        </div>
      )}
    </form>
  );
}
