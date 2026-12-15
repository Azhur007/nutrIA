"use client";

import { createContext, useCallback, useContext, useEffect, useState, type ReactNode } from "react";
import { useRouter } from "next/navigation";
import { api, ApiError } from "./api";
import type { Perfil, Usuario } from "./tipos";

interface Sessao {
  usuario: Usuario;
  atualizar: () => Promise<void>;
  sair: () => Promise<void>;
}

const ContextoSessao = createContext<Sessao | null>(null);

export const LOGIN_POR_PERFIL: Record<Perfil, string> = {
  profissional: "/login",
  paciente: "/entrar",
};

export const INICIO_POR_PERFIL: Record<Perfil, string> = {
  profissional: "/profissional",
  paciente: "/paciente",
};

export function ProvedorSessao({ perfil, children }: { perfil: Perfil; children: ReactNode }) {
  const router = useRouter();
  const [usuario, setUsuario] = useState<Usuario | null>(null);
  const [falhou, setFalhou] = useState(false);

  const aplicar = useCallback((eu: Usuario) => {
    if (eu.perfil !== perfil) {
      router.replace(INICIO_POR_PERFIL[eu.perfil]);
      return;
    }
    setUsuario(eu);
  }, [perfil, router]);

  const tratar = useCallback((e: unknown) => {
    if (e instanceof ApiError && (e.status === 401 || e.status === 403)) {
      router.replace(LOGIN_POR_PERFIL[perfil]);
    } else {
      setFalhou(true);
    }
  }, [perfil, router]);

  const carregar = useCallback(() => api<Usuario>("/auth/me").then(aplicar, tratar), [aplicar, tratar]);

  useEffect(() => {
    let ativo = true;
    api<Usuario>("/auth/me").then(
      (eu) => { if (ativo) aplicar(eu); },
      (e: unknown) => { if (ativo) tratar(e); },
    );
    return () => { ativo = false; };
  }, [aplicar, tratar]);

  const tentarNovamente = useCallback(() => {
    setFalhou(false);
    void carregar();
  }, [carregar]);

  const sair = useCallback(async () => {
    try {
      await api<void>("/auth/logout", { metodo: "POST" });
    } finally {
      setUsuario(null);
      router.replace(LOGIN_POR_PERFIL[perfil]);
    }
  }, [perfil, router]);

  if (falhou) {
    return (
      <div className="carregando" role="alert">
        <div className="pilha">
          <p>Não foi possível conectar ao servidor.</p>
          <button className="botao" type="button" onClick={tentarNovamente}>Tentar novamente</button>
        </div>
      </div>
    );
  }
  if (!usuario) {
    return <div className="carregando" role="status">Carregando…</div>;
  }
  return (
    <ContextoSessao.Provider value={{ usuario, atualizar: carregar, sair }}>{children}</ContextoSessao.Provider>
  );
}

export function useSessao(): Sessao {
  const sessao = useContext(ContextoSessao);
  if (!sessao) throw new Error("useSessao fora do ProvedorSessao");
  return sessao;
}

export function useDados<T>(caminho: string | null) {
  const [dados, setDados] = useState<T | null>(null);
  const [erro, setErro] = useState<string | null>(null);
  const [versao, setVersao] = useState(0);

  useEffect(() => {
    if (!caminho) return;
    let ativo = true;
    api<T>(caminho)
      .then((d) => {
        if (ativo) {
          setDados(d);
          setErro(null);
        }
      })
      .catch((e: unknown) => {
        if (ativo) setErro(e instanceof Error ? e.message : "Erro ao carregar.");
      });
    return () => {
      ativo = false;
    };
  }, [caminho, versao]);

  const recarregar = useCallback(() => setVersao((v) => v + 1), []);
  return { dados, erro, recarregar, setDados };
}
