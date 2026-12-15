"use client";

import { useParams, useRouter } from "next/navigation";
import { useState, type FormEvent } from "react";
import { Aviso } from "@/components/Aviso";
import { AreaTexto, Campo } from "@/components/Campo";
import { CartaoComposicao, FotosRegistro, GradeMedidas } from "@/components/Corpo";
import { EditorPlano } from "@/components/EditorPlano";
import { Modal } from "@/components/Modal";
import { PilulaStatus } from "@/components/Pilula";
import { api, ApiError, idSeguro } from "@/lib/api";
import { data, dataEHora, iniciais, numero } from "@/lib/formato";
import { useDados } from "@/lib/sessao";
import type { Consulta, PacienteDetalhe, Plano } from "@/lib/tipos";

export default function AvaliacaoPaciente() {
  const parametros = useParams<{ id: string }>();
  const router = useRouter();
  const id = idSeguro(parametros.id);
  const { dados: p, erro, setDados } = useDados<PacienteDetalhe>(id ? `/profissional/pacientes/${id}` : null);
  const [mensagem, setMensagem] = useState<string | null>(null);
  const [falha, setFalha] = useState<string | null>(null);
  const [confirmarDesativar, setConfirmarDesativar] = useState(false);
  const [consulta, setConsulta] = useState({ dataHora: "", observacao: "" });

  if (!id) return <Aviso tipo="erro">Paciente inválido.</Aviso>;
  if (erro) return <Aviso tipo="erro">{erro}</Aviso>;
  if (!p) return <p className="muted" role="status">Carregando avaliação…</p>;

  const ultimo = p.registros[p.registros.length - 1];

  async function acao(fn: () => Promise<unknown>, sucesso: string) {
    setFalha(null);
    setMensagem(null);
    try {
      await fn();
      setMensagem(sucesso);
    } catch (e) {
      setFalha(e instanceof ApiError ? e.message : "Não foi possível concluir a ação.");
    }
  }

  async function registrarConsulta(e: FormEvent) {
    e.preventDefault();
    if (!consulta.dataHora) return setFalha("Informe a data e o horário da consulta.");
    await acao(async () => {
      const nova = await api<Consulta>(`/profissional/pacientes/${id}/consultas`, {
        metodo: "POST", corpo: { dataHora: consulta.dataHora, observacao: consulta.observacao.trim() || null },
      });
      setDados((atual) => (atual ? { ...atual, consultas: [nova, ...atual.consultas] } : atual));
      setConsulta({ dataHora: "", observacao: "" });
    }, "Consulta registrada.");
  }

  return (
    <>
      <div className="cabecalho-pagina">
        <div>
          <p className="eyebrow">Avaliação do paciente</p>
          <h1>Um olhar completo sobre a jornada.</h1>
          <p className="subtitulo">Revise medidas, fotos e os indicadores calculados antes de ajustar e aprovar o plano.</p>
        </div>
        <button type="button" className="botao botao-secundario" onClick={() => router.push("/profissional/acompanhamento?paciente=" + p.id)}>
          Ver acompanhamento
        </button>
      </div>
      {mensagem && <Aviso>{mensagem}</Aviso>}
      {falha && <Aviso tipo="erro">{falha}</Aviso>}

      <section className="cartao linha-entre">
        <div className="pessoa">
          <span className="avatar avatar-grande">{iniciais(p.nome)}</span>
          <div>
            <div className="linha"><h2>{p.nome}</h2><PilulaStatus status={p.status} /></div>
            <div className="muted">{p.email} · {p.telefone} · CPF {p.cpf ?? "—"}</div>
            <div className="muted">
              {p.idade !== null ? `${p.idade} anos` : "Idade não informada"} · Objetivo: {p.objetivo ?? "—"} ·
              {p.dataConsentimento ? ` Consentimento LGPD em ${data(p.dataConsentimento)}` : " Aguardando primeiro acesso"}
            </div>
          </div>
        </div>
        <div className="linha">
          <button type="button" className="botao botao-secundario"
            onClick={() => void acao(() => api(`/profissional/pacientes/${id}/convite`, { metodo: "POST" }), "Novo link de acesso enviado por e-mail.")}>
            Reenviar link de acesso
          </button>
          <button type="button" className="botao botao-perigo" onClick={() => setConfirmarDesativar(true)}>Desativar</button>
        </div>
      </section>

      <div className="grade-2">
        <section className="cartao">
          <div className="cartao-titulo"><h2>Perfil e medidas corporais</h2><span className="muted">Último registro: {data(ultimo?.data)}</span></div>
          {ultimo ? <GradeMedidas medidas={ultimo.medidas} /> : <p className="vazio">O paciente ainda não enviou medidas.</p>}
          <div className="pilha">
            <span />
            <div className="muted"><strong>Rotina:</strong> {p.rotina ?? "—"}</div>
            <div className="muted"><strong>Restrições alimentares:</strong> {p.restricaoAlimentar ?? "—"}</div>
          </div>
        </section>
        <section className="cartao">
          <div className="cartao-titulo"><h2>Indicadores corporais</h2><span className="selo">Cálculo automático</span></div>
          <CartaoComposicao composicao={p.composicao} />
          {p.variacao && (
            <p className="muted">
              Desde o primeiro registro: peso {numero(p.variacao.peso, 1)} kg · barriga {numero(p.variacao.barriga, 1)} cm
            </p>
          )}
        </section>
      </div>

      <section className="cartao">
        <div className="cartao-titulo"><h2>Registros fotográficos</h2><span className="muted">Frente, lateral e costas</span></div>
        <FotosRegistro fotos={ultimo?.fotos ?? []} urlFoto={(fotoId) => `/api/profissional/pacientes/${p.id}/fotos/${fotoId}`} />
      </section>

      <section className="cartao">
        <div className="cartao-titulo">
          <h2>Plano alimentar</h2>
          {p.plano?.aprovado && <span className="selo">Revisado e aprovado em {data(p.plano.dataAprovacao)}</span>}
        </div>
        <EditorPlano key={p.plano ? `${p.plano.id}-${p.plano.aprovado}` : "novo"} pacienteId={p.id} plano={p.plano}
          aoMudar={(plano: Plano) => setDados((atual) => (atual ? { ...atual, plano, status: plano.aprovado ? "EM_ACOMPANHAMENTO" : atual.registros.length ? "AVALIACAO_PENDENTE" : "AGUARDANDO_ENVIO" } : atual))} />
      </section>

      <section className="cartao">
        <div className="cartao-titulo"><h2>Consultas e observações</h2></div>
        <form className="grade-3" onSubmit={(e) => void registrarConsulta(e)}>
          <Campo rotulo="Data e horário" type="datetime-local" value={consulta.dataHora} onChange={(e) => setConsulta((c) => ({ ...c, dataHora: e.target.value }))} />
          <AreaTexto rotulo="Observação" maxLength={1000} rows={1} value={consulta.observacao} onChange={(e) => setConsulta((c) => ({ ...c, observacao: e.target.value }))} />
          <div className="campo"><span className="muted">&nbsp;</span><button type="submit" className="botao">Registrar consulta</button></div>
        </form>
        {p.consultas.length === 0 ? <p className="vazio">Nenhuma consulta registrada.</p> : (
          <div className="tabela-rolagem"><table className="tabela">
            <thead><tr><th scope="col">Data</th><th scope="col">Observação</th></tr></thead>
            <tbody>{p.consultas.map((c) => <tr key={c.id}><td>{dataEHora(c.dataHora)}</td><td>{c.observacao ?? "—"}</td></tr>)}</tbody>
          </table></div>
        )}
      </section>

      <Modal titulo="Desativar paciente?" subtitulo="O acesso do paciente será bloqueado e as sessões abertas serão encerradas. Os dados continuam guardados (exclusão lógica)."
        aberto={confirmarDesativar} aoFechar={() => setConfirmarDesativar(false)}>
        <div className="modal-acoes">
          <button type="button" className="botao botao-secundario" onClick={() => setConfirmarDesativar(false)}>Cancelar</button>
          <button type="button" className="botao botao-perigo" onClick={() => void acao(async () => {
            await api(`/profissional/pacientes/${id}`, { metodo: "DELETE" });
            router.replace("/profissional/pacientes");
          }, "Paciente desativado.")}>Desativar paciente</button>
        </div>
      </Modal>
    </>
  );
}
