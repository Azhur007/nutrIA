"use client";

import { useState, type FormEvent } from "react";
import { Aviso } from "@/components/Aviso";
import { Campo } from "@/components/Campo";
import { IconeMais } from "@/components/Icones";
import { Metrica } from "@/components/Metrica";
import { Modal } from "@/components/Modal";
import { PilulaAtiva } from "@/components/Pilula";
import { api, ApiError } from "@/lib/api";
import { iniciais } from "@/lib/formato";
import { useDados } from "@/lib/sessao";
import type { Indicadores, MembroEquipe } from "@/lib/tipos";
import { emailValido, nomeValido, somenteDigitos, telefoneValido } from "@/lib/validacao";

const VAZIO = { nome: "", email: "", telefone: "", crnNumero: "", crnRegional: "CRN-3" };

export default function Gerenciamento() {
  const { dados: equipe, erro, recarregar } = useDados<MembroEquipe[]>("/profissional/equipe");
  const { dados: indicadores } = useDados<Indicadores>("/profissional/indicadores");
  const [aberto, setAberto] = useState(false);
  const [form, setForm] = useState(VAZIO);
  const [erros, setErros] = useState<Record<string, string>>({});
  const [falha, setFalha] = useState<string | null>(null);
  const [sucesso, setSucesso] = useState(false);

  async function cadastrar(e: FormEvent) {
    e.preventDefault();
    setFalha(null);
    const v: Record<string, string> = {};
    if (!nomeValido(form.nome)) v.nome = "Informe o nome completo.";
    if (!emailValido(form.email)) v.email = "E-mail inválido.";
    if (!telefoneValido(form.telefone)) v.telefone = "Telefone com DDD.";
    if (!/^[0-9]{3,10}$/.test(form.crnNumero)) v.crnNumero = "Apenas números.";
    if (!/^CRN-[0-9]{1,2}$/.test(form.crnRegional)) v.crnRegional = "Formato CRN-3.";
    setErros(v);
    if (Object.keys(v).length) return;
    try {
      await api("/profissional/equipe", { metodo: "POST", corpo: { ...form, nome: form.nome.trim(), email: form.email.trim(), telefone: somenteDigitos(form.telefone) } });
      setAberto(false);
      setForm(VAZIO);
      setSucesso(true);
      recarregar();
    } catch (falhaApi) {
      if (falhaApi instanceof ApiError) {
        setErros(falhaApi.campos);
        setFalha(falhaApi.message);
      } else {
        setFalha("Não foi possível cadastrar.");
      }
    }
  }

  const mudar = (campo: keyof typeof VAZIO) => (e: { target: { value: string } }) => setForm((f) => ({ ...f, [campo]: e.target.value }));

  return (
    <>
      <div className="cabecalho-pagina">
        <div>
          <p className="eyebrow">Gerenciamento</p>
          <h1>Equipe de nutricionistas.</h1>
          <p className="subtitulo">Profissionais com acesso à plataforma e indicadores gerais do sistema.</p>
        </div>
        <button type="button" className="botao" onClick={() => setAberto(true)}><IconeMais tamanho={18} /> Cadastrar profissional</button>
      </div>
      <Aviso>Acesso responsável: cada profissional vê apenas os pacientes vinculados a ele. Novos profissionais recebem um link por e-mail para criar a senha.</Aviso>
      {sucesso && <Aviso>Profissional cadastrado. O link de primeiro acesso foi enviado por e-mail.</Aviso>}
      {erro && <Aviso tipo="erro">{erro}</Aviso>}
      {indicadores && (
        <div className="grade-3">
          <Metrica rotulo="Profissionais ativos" valor={indicadores.profissionaisAtivos} destaque />
          <Metrica rotulo="Pacientes ativos" valor={indicadores.pacientesAtivos} />
          <Metrica rotulo="Planos aprovados / pendentes" valor={`${indicadores.planosAprovados} / ${indicadores.planosPendentes}`} />
        </div>
      )}
      <section className="cartao">
        <div className="cartao-titulo"><h2>Profissionais</h2></div>
        {!equipe ? <p className="muted" role="status">Carregando…</p> : (
          <div className="tabela-rolagem"><table className="tabela">
            <thead><tr><th scope="col">Profissional</th><th scope="col">CRN</th><th scope="col">Pacientes</th><th scope="col">Situação</th></tr></thead>
            <tbody>
              {equipe.map((m) => (
                <tr key={m.id}>
                  <td><div className="pessoa"><span className="avatar">{iniciais(m.nome)}</span><div><strong>{m.nome}</strong><div className="muted">{m.email}</div></div></div></td>
                  <td>{m.crnRegional} {m.crnNumero}</td>
                  <td>{m.pacientes}</td>
                  <td><PilulaAtiva ativo={m.ativo} /></td>
                </tr>
              ))}
            </tbody>
          </table></div>
        )}
      </section>
      <Modal titulo="Cadastrar profissional" subtitulo="O profissional receberá um link para criar a senha." aberto={aberto} aoFechar={() => setAberto(false)}>
        <form className="pilha" onSubmit={(e) => void cadastrar(e)} noValidate>
          {falha && <Aviso tipo="erro">{falha}</Aviso>}
          <div className="grade-2">
            <Campo rotulo="Nome completo" required value={form.nome} onChange={mudar("nome")} erro={erros.nome} maxLength={150} />
            <Campo rotulo="E-mail" required type="email" value={form.email} onChange={mudar("email")} erro={erros.email} maxLength={254} />
            <Campo rotulo="Telefone" required value={form.telefone} onChange={mudar("telefone")} erro={erros.telefone} inputMode="tel" maxLength={15} />
            <Campo rotulo="Número do CRN" required value={form.crnNumero} onChange={mudar("crnNumero")} erro={erros.crnNumero} inputMode="numeric" maxLength={10} />
            <Campo rotulo="Regional do CRN" required value={form.crnRegional} onChange={mudar("crnRegional")} erro={erros.crnRegional} maxLength={6} />
          </div>
          <div className="modal-acoes">
            <button type="button" className="botao botao-secundario" onClick={() => setAberto(false)}>Cancelar</button>
            <button type="submit" className="botao">Cadastrar profissional</button>
          </div>
        </form>
      </Modal>
    </>
  );
}
