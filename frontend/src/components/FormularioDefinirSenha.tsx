"use client";

import Link from "next/link";
import { useEffect, useState, type FormEvent } from "react";
import { api, ApiError } from "@/lib/api";
import { LOGIN_POR_PERFIL } from "@/lib/sessao";
import type { TokenInfo } from "@/lib/tipos";
import { problemasSenha } from "@/lib/validacao";
import { Aviso } from "./Aviso";
import { CampoSenha } from "./Campo";
import { TermoConsentimento } from "./TermoConsentimento";

const UUID = /^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$/i;

export function FormularioDefinirSenha({ token }: { token: string }) {
  const [info, setInfo] = useState<TokenInfo | null>(null);
  const [invalido, setInvalido] = useState(!UUID.test(token));
  const [senha, setSenha] = useState("");
  const [confirmacao, setConfirmacao] = useState("");
  const [aceite, setAceite] = useState(false);
  const [erro, setErro] = useState<string | null>(null);
  const [concluido, setConcluido] = useState(false);
  const [enviando, setEnviando] = useState(false);

  useEffect(() => {
    if (!UUID.test(token)) return;
    api<TokenInfo>(`/auth/token/${encodeURIComponent(token)}`)
      .then(setInfo)
      .catch(() => setInvalido(true));
  }, [token]);

  async function enviar(e: FormEvent) {
    e.preventDefault();
    setErro(null);
    const problemas = problemasSenha(senha);
    if (problemas.length) return setErro(problemas.join(" "));
    if (senha !== confirmacao) return setErro("A confirmação não confere com a senha.");
    if (info?.precisaConsentimento && !aceite) return setErro("Para continuar, leia e aceite o termo de consentimento.");
    setEnviando(true);
    try {
      await api<void>("/auth/definir-senha", { metodo: "POST", corpo: { token, senha, aceiteTermo: aceite } });
      setConcluido(true);
    } catch (falha) {
      setErro(falha instanceof ApiError ? falha.message : "Não foi possível salvar a senha.");
    } finally {
      setEnviando(false);
    }
  }

  if (invalido) {
    return (
      <div className="pilha">
        <Aviso tipo="erro">Este link é inválido ou expirou. Solicite um novo link de acesso.</Aviso>
        <Link className="botao" href="/recuperar-senha">Solicitar novo link</Link>
      </div>
    );
  }
  if (!info) return <p className="muted" role="status">Verificando o link…</p>;
  if (concluido) {
    return (
      <div className="pilha">
        <Aviso>Senha criada com sucesso. Agora é só entrar.</Aviso>
        <Link className="botao" href={LOGIN_POR_PERFIL[info.perfil]}>Ir para o login</Link>
      </div>
    );
  }
  return (
    <form className="pilha" onSubmit={enviar} noValidate>
      <div>
        <h1>Olá, {info.nome}. Vamos criar sua senha.</h1>
        <p className="subtitulo">Escolha uma senha de 8 a 64 caracteres, combinando letras e números.</p>
      </div>
      {erro && <Aviso tipo="erro">{erro}</Aviso>}
      <CampoSenha rotulo="Nova senha" autoComplete="new-password" value={senha} maxLength={64}
        onChange={(e) => setSenha(e.target.value)} />
      <CampoSenha rotulo="Confirme a senha" autoComplete="new-password" value={confirmacao} maxLength={64}
        onChange={(e) => setConfirmacao(e.target.value)} />
      {info.precisaConsentimento && (
        <>
          <TermoConsentimento />
          <label className="checkbox">
            <input type="checkbox" checked={aceite} onChange={(e) => setAceite(e.target.checked)} />
            <span>Li e aceito o termo de consentimento para o tratamento dos meus dados.</span>
          </label>
        </>
      )}
      <button type="submit" className="botao botao-largo" disabled={enviando}>
        {enviando ? "Salvando…" : "Criar senha e continuar"}
      </button>
    </form>
  );
}
