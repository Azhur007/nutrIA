"use client";

import { useState, type FormEvent } from "react";
import { api, ApiError } from "@/lib/api";
import { cpfValido, decimal, emailValido, nomeValido, somenteDigitos, telefoneValido } from "@/lib/validacao";
import { Aviso } from "./Aviso";
import { Campo } from "./Campo";
import { Modal } from "./Modal";

const VAZIO = { nome: "", cpf: "", dataNasc: "", email: "", telefone: "", objetivo: "Emagrecimento", peso: "", altura: "" };

export function CadastroPaciente({ aberto, aoFechar, aoCadastrar, nomeProfissional }: {
  aberto: boolean;
  aoFechar: () => void;
  aoCadastrar: () => void;
  nomeProfissional: string;
}) {
  const [form, setForm] = useState(VAZIO);
  const [erros, setErros] = useState<Record<string, string>>({});
  const [erroGeral, setErroGeral] = useState<string | null>(null);
  const [enviando, setEnviando] = useState(false);
  const mudar = (campo: keyof typeof VAZIO) => (e: { target: { value: string } }) =>
    setForm((f) => ({ ...f, [campo]: e.target.value }));

  function validar(): Record<string, string> {
    const e: Record<string, string> = {};
    if (!nomeValido(form.nome)) e.nome = "Informe o nome completo (apenas letras).";
    if (!cpfValido(form.cpf)) e.cpf = "CPF inválido.";
    if (!form.dataNasc || new Date(form.dataNasc) >= new Date()) e.dataNasc = "Data de nascimento inválida.";
    if (!emailValido(form.email)) e.email = "E-mail inválido.";
    if (!telefoneValido(form.telefone)) e.telefone = "Telefone com DDD (10 ou 11 números).";
    const peso = decimal(form.peso);
    if (peso === null || peso < 20 || peso > 400) e.peso = "Peso entre 20 e 400 kg.";
    const altura = decimal(form.altura);
    if (altura === null || altura < 0.5 || altura > 2.6) e.altura = "Altura em metros (ex.: 1,65).";
    return e;
  }

  async function enviar(evento: FormEvent) {
    evento.preventDefault();
    setErroGeral(null);
    const encontrados = validar();
    setErros(encontrados);
    if (Object.keys(encontrados).length) return;
    setEnviando(true);
    try {
      await api("/profissional/pacientes", {
        metodo: "POST",
        corpo: {
          nome: form.nome.trim(),
          cpf: somenteDigitos(form.cpf),
          dataNasc: form.dataNasc,
          email: form.email.trim(),
          telefone: somenteDigitos(form.telefone),
          objetivo: form.objetivo,
          peso: decimal(form.peso),
          altura: decimal(form.altura),
        },
      });
      setForm(VAZIO);
      aoCadastrar();
    } catch (falha) {
      if (falha instanceof ApiError) {
        setErros(falha.campos);
        setErroGeral(falha.message);
      } else {
        setErroGeral("Não foi possível cadastrar. Tente novamente.");
      }
    } finally {
      setEnviando(false);
    }
  }

  return (
    <Modal titulo="Cadastrar paciente" subtitulo="Preencha os dados para iniciar o acompanhamento." aberto={aberto} aoFechar={aoFechar}>
      <form className="pilha" onSubmit={enviar} noValidate>
        {erroGeral && <Aviso tipo="erro">{erroGeral}</Aviso>}
        <div className="grade-2">
          <Campo rotulo="Nome completo" required value={form.nome} onChange={mudar("nome")} erro={erros.nome} maxLength={150} autoComplete="off" />
          <Campo rotulo="CPF" required value={form.cpf} onChange={mudar("cpf")} erro={erros.cpf} inputMode="numeric" maxLength={14} placeholder="000.000.000-00" />
          <Campo rotulo="Data de nascimento" required type="date" value={form.dataNasc} onChange={mudar("dataNasc")} erro={erros.dataNasc} />
          <Campo rotulo="E-mail" required type="email" value={form.email} onChange={mudar("email")} erro={erros.email} maxLength={254} />
          <Campo rotulo="Telefone" required value={form.telefone} onChange={mudar("telefone")} erro={erros.telefone} inputMode="tel" maxLength={15} placeholder="(11) 91234-5678" />
          <div className="campo">
            <label htmlFor="objetivo-paciente">Objetivo</label>
            <select id="objetivo-paciente" className="entrada" value={form.objetivo} onChange={mudar("objetivo")}>
              <option>Emagrecimento</option>
              <option>Ganho de massa</option>
              <option>Manutenção</option>
            </select>
          </div>
          <Campo rotulo="Peso (kg)" required value={form.peso} onChange={mudar("peso")} erro={erros.peso} inputMode="decimal" placeholder="72,4" />
          <Campo rotulo="Altura (m)" required value={form.altura} onChange={mudar("altura")} erro={erros.altura} inputMode="decimal" placeholder="1,65" />
        </div>
        <Aviso>
          O paciente será vinculado a {nomeProfissional} e receberá por e-mail um link para criar a senha e aceitar o termo de consentimento (LGPD).
        </Aviso>
        <div className="modal-acoes">
          <button type="button" className="botao botao-secundario" onClick={aoFechar}>Cancelar</button>
          <button type="submit" className="botao" disabled={enviando}>{enviando ? "Cadastrando…" : "Cadastrar paciente"}</button>
        </div>
      </form>
    </Modal>
  );
}
