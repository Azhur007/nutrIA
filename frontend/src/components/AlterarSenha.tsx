"use client";

import { useState, type FormEvent } from "react";
import { api, ApiError } from "@/lib/api";
import { problemasSenha } from "@/lib/validacao";
import { Aviso } from "./Aviso";
import { CampoSenha } from "./Campo";
import { Modal } from "./Modal";

export function AlterarSenha({ aberto, aoFechar, email }: { aberto: boolean; aoFechar: () => void; email: string }) {
  const [atual, setAtual] = useState("");
  const [nova, setNova] = useState("");
  const [confirmacao, setConfirmacao] = useState("");
  const [erro, setErro] = useState<string | null>(null);
  const [sucesso, setSucesso] = useState(false);
  const [enviando, setEnviando] = useState(false);

  async function enviar(e: FormEvent) {
    e.preventDefault();
    setErro(null);
    const problemas = problemasSenha(nova, email);
    if (problemas.length) return setErro(problemas.join(" "));
    if (nova !== confirmacao) return setErro("A confirmação não confere com a nova senha.");
    setEnviando(true);
    try {
      await api<void>("/auth/alterar-senha", { metodo: "POST", corpo: { senhaAtual: atual, novaSenha: nova } });
      setSucesso(true);
      setAtual("");
      setNova("");
      setConfirmacao("");
    } catch (falha) {
      setErro(falha instanceof ApiError ? falha.message : "Não foi possível alterar a senha.");
    } finally {
      setEnviando(false);
    }
  }

  function fechar() {
    setErro(null);
    setSucesso(false);
    aoFechar();
  }

  return (
    <Modal titulo="Alterar senha" subtitulo="As outras sessões abertas com a sua conta serão encerradas." aberto={aberto}
      aoFechar={fechar}>
      <form className="pilha" onSubmit={enviar} noValidate>
        {erro && <Aviso tipo="erro">{erro}</Aviso>}
        {sucesso && <Aviso>Senha alterada com sucesso.</Aviso>}
        <CampoSenha rotulo="Senha atual" value={atual} onChange={(e) => setAtual(e.target.value)} autoComplete="current-password" required maxLength={128} />
        <CampoSenha rotulo="Nova senha" value={nova} onChange={(e) => setNova(e.target.value)} autoComplete="new-password" required maxLength={64} />
        <CampoSenha rotulo="Confirme a nova senha" value={confirmacao} onChange={(e) => setConfirmacao(e.target.value)} autoComplete="new-password" required maxLength={64} />
        <p className="muted">Use de 8 a 64 caracteres, combinando letras e números.</p>
        <div className="modal-acoes">
          <button type="button" className="botao botao-secundario" onClick={fechar}>Fechar</button>
          <button type="submit" className="botao" disabled={enviando}>{enviando ? "Salvando…" : "Alterar senha"}</button>
        </div>
      </form>
    </Modal>
  );
}
