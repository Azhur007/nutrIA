"use client";

import { useState, type FormEvent } from "react";
import { Aviso } from "@/components/Aviso";
import { AreaTexto, Campo } from "@/components/Campo";
import { api, ApiError } from "@/lib/api";
import { data } from "@/lib/formato";
import { useDados, useSessao } from "@/lib/sessao";
import type { PerfilPaciente } from "@/lib/tipos";
import { nomeValido, somenteDigitos, telefoneValido } from "@/lib/validacao";

export default function MeuPerfil() {
  const { dados: perfil, erro } = useDados<PerfilPaciente>("/paciente/perfil");
  if (erro) return <Aviso tipo="erro">{erro}</Aviso>;
  if (!perfil) return <p className="muted" role="status">Carregando…</p>;
  return <FormularioPerfil perfil={perfil} />;
}

function FormularioPerfil({ perfil }: { perfil: PerfilPaciente }) {
  const { atualizar } = useSessao();
  const [f, setF] = useState({
    nome: perfil.nome, telefone: perfil.telefone, objetivo: perfil.objetivo ?? "", rotina: perfil.rotina ?? "",
    restricao: perfil.restricaoAlimentar ?? "", voz: perfil.comandoVoz,
  });
  const [falha, setFalha] = useState<string | null>(null);
  const [ok, setOk] = useState(false);

  async function salvar(e: FormEvent) {
    e.preventDefault();
    setFalha(null); setOk(false);
    if (!nomeValido(f.nome)) return setFalha("Informe o nome completo (apenas letras).");
    if (!telefoneValido(f.telefone)) return setFalha("Telefone com DDD (10 ou 11 números).");
    try {
      await api("/paciente/perfil", { metodo: "PUT", corpo: { nome: f.nome.trim(), telefone: somenteDigitos(f.telefone), comandoVoz: f.voz, objetivo: f.objetivo, rotina: f.rotina, restricaoAlimentar: f.restricao } });
      setOk(true);
      await atualizar();
    } catch (x) {
      setFalha(x instanceof ApiError ? x.message : "Não foi possível salvar.");
    }
  }

  return (
    <>
      <div className="cabecalho-pagina"><div><p className="eyebrow">Meu perfil</p><h1>Seus dados, do seu jeito.</h1></div></div>
      {ok && <Aviso>Alterações salvas.</Aviso>}
      {falha && <Aviso tipo="erro">{falha}</Aviso>}
      <form className="pilha" onSubmit={(e) => void salvar(e)} noValidate>
        <section className="cartao pilha">
          <h2>Dados pessoais</h2>
          <div className="grade-2">
            <Campo rotulo="Nome completo" value={f.nome} maxLength={150} onChange={(e) => setF({ ...f, nome: e.target.value })} />
            <Campo rotulo="Telefone" value={f.telefone} maxLength={15} inputMode="tel" onChange={(e) => setF({ ...f, telefone: e.target.value })} />
            <Campo rotulo="E-mail" value={perfil.email} readOnly ajuda="Para alterar o e-mail, fale com a sua nutricionista." />
            <Campo rotulo="CPF" value={perfil.cpf ?? ""} readOnly />
            <Campo rotulo="Objetivo" value={f.objetivo} maxLength={255} onChange={(e) => setF({ ...f, objetivo: e.target.value })} />
          </div>
          <AreaTexto rotulo="Rotina" maxLength={1000} value={f.rotina} onChange={(e) => setF({ ...f, rotina: e.target.value })} />
          <AreaTexto rotulo="Restrições alimentares" maxLength={1000} value={f.restricao} onChange={(e) => setF({ ...f, restricao: e.target.value })} />
        </section>
        <section className="cartao linha-entre">
          <div><h2>Comando por voz</h2><p className="muted">Navegue falando: “abrir meu plano”, “minha evolução”, “sair”.</p></div>
          <label className="interruptor">
            <input type="checkbox" checked={f.voz} onChange={(e) => setF({ ...f, voz: e.target.checked })} aria-label="Ativar comando por voz" />
            <span className="trilho" />
          </label>
        </section>
        <Aviso>Seus dados merecem cuidado. {perfil.dataConsentimento ? `Você aceitou o termo de consentimento (LGPD) em ${data(perfil.dataConsentimento)}.` : ""}</Aviso>
        <div><button type="submit" className="botao">Salvar alterações</button></div>
      </form>
    </>
  );
}
