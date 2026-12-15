"use client";

import { useEffect, useState } from "react";
import { api, ApiError } from "@/lib/api";
import { inteiro, nomeRefeicao, proximoHorario } from "@/lib/formato";
import type { Alimento, Plano } from "@/lib/tipos";
import { decimal, nomeAlimentoValido, normalizarNome } from "@/lib/validacao";
import { Aviso } from "./Aviso";
import { AreaTexto, Campo } from "./Campo";
import { BarraProgresso } from "./GraficoLinha";
import { IconeLixo, IconeMais } from "./Icones";

interface ItemEdicao { chave: number; alimento: string; kcal: string }
interface RefeicaoEdicao { chave: number; horario: string; itens: ItemEdicao[] }

let contadorChaves = 1;
const nova = () => contadorChaves++;

export function EditorPlano({ pacienteId, plano, aoMudar }: { pacienteId: number; plano: Plano | null; aoMudar: (p: Plano) => void }) {
  const [alimentos, setAlimentos] = useState<Alimento[]>([]);
  const [meta, setMeta] = useState(plano ? String(plano.caloriaDiaria) : "1800");
  const [obs, setObs] = useState(plano?.obsProfissional ?? "");
  const [refeicoes, setRefeicoes] = useState<RefeicaoEdicao[]>(() =>
    plano && plano.refeicoes.length
      ? plano.refeicoes.map((r) => ({
          chave: nova(),
          horario: r.horario.slice(0, 5),
          itens: r.itens.map((i) => ({ chave: nova(), alimento: i.alimento, kcal: String(i.caloriaPorcao) })),
        }))
      : [{ chave: nova(), horario: "07:30", itens: [{ chave: nova(), alimento: "", kcal: "" }] }],
  );
  const [alterado, setAlterado] = useState(false);
  const [revisado, setRevisado] = useState(false);
  const [obsAprovacao, setObsAprovacao] = useState("");
  const [erro, setErro] = useState<string | null>(null);
  const [mensagem, setMensagem] = useState<string | null>(null);
  const [ocupado, setOcupado] = useState(false);

  useEffect(() => {
    api<Alimento[]>("/profissional/alimentos").then(setAlimentos).catch(() => setAlimentos([]));
  }, []);
  const listaSugestoes = `sugestoes-alimentos-${pacienteId}`;

  const metaNumero = decimal(meta) ?? 0;
  const total = refeicoes.reduce((s, r) => s + r.itens.reduce((t, i) => t + (decimal(i.kcal) ?? 0), 0), 0);
  const marcar = () => { setAlterado(true); setMensagem(null); };

  function atualizarRefeicao(chave: number, mudanca: Partial<RefeicaoEdicao>) {
    setRefeicoes((rs) => rs.map((r) => (r.chave === chave ? { ...r, ...mudanca } : r)));
    marcar();
  }
  function atualizarItem(rChave: number, iChave: number, mudanca: Partial<ItemEdicao>) {
    setRefeicoes((rs) => rs.map((r) => r.chave !== rChave ? r : { ...r, itens: r.itens.map((i) => (i.chave === iChave ? { ...i, ...mudanca } : i)) }));
    marcar();
  }

  async function salvar() {
    setErro(null);
    if (!metaNumero || metaNumero < 500 || metaNumero > 9999.99) return setErro("Informe uma meta diária entre 500 e 9.999 kcal.");
    const corpo = {
      caloriaDiaria: metaNumero,
      obsProfissional: obs.trim() || null,
      refeicoes: refeicoes.map((r) => ({
        horario: r.horario,
        itens: r.itens.map((i) => ({ alimento: normalizarNome(i.alimento), caloriaPorcao: decimal(i.kcal) })),
      })),
    };
    if (corpo.refeicoes.some((r) => !/^\d{2}:\d{2}$/.test(r.horario) || r.itens.length === 0 || r.itens.some((i) => !i.alimento || !i.caloriaPorcao))) {
      return setErro("Preencha horário, alimento e calorias de todos os itens.");
    }
    const invalido = corpo.refeicoes.flatMap((r) => r.itens).find((i) => !nomeAlimentoValido(i.alimento));
    if (invalido) return setErro(`O nome "${invalido.alimento.slice(0, 40)}" não é válido. Use letras, números e pontuação simples (até 100 caracteres).`);
    for (const r of corpo.refeicoes) {
      const vistos = new Set<string>();
      for (const i of r.itens) {
        const chave = i.alimento.toLocaleLowerCase("pt-BR");
        if (vistos.has(chave)) return setErro(`O alimento "${i.alimento}" aparece repetido na refeição das ${r.horario}.`);
        vistos.add(chave);
      }
    }
    setOcupado(true);
    try {
      const salvo = await api<Plano>(`/profissional/pacientes/${pacienteId}/plano`, { metodo: "PUT", corpo });
      setAlterado(false);
      setMensagem("Plano salvo. Revise e aprove para liberar ao paciente.");
      aoMudar(salvo);
      api<Alimento[]>("/profissional/alimentos").then(setAlimentos).catch(() => undefined);
    } catch (falha) {
      setErro(falha instanceof ApiError ? falha.message : "Não foi possível salvar o plano.");
    } finally {
      setOcupado(false);
    }
  }

  async function aprovar() {
    setErro(null);
    setOcupado(true);
    try {
      const aprovado = await api<Plano>(`/profissional/pacientes/${pacienteId}/plano/aprovacao`, {
        metodo: "POST", corpo: { revisado, observacao: obsAprovacao.trim() || null },
      });
      setMensagem("Plano aprovado e registrado na consulta do paciente.");
      setRevisado(false);
      aoMudar(aprovado);
    } catch (falha) {
      setErro(falha instanceof ApiError ? falha.message : "Não foi possível aprovar o plano.");
    } finally {
      setOcupado(false);
    }
  }

  return (
    <div className="pilha">
      <datalist id={listaSugestoes}>
        {alimentos.map((a) => <option key={a.id} value={a.nome} />)}
      </datalist>
      {erro && <Aviso tipo="erro">{erro}</Aviso>}
      {mensagem && <Aviso>{mensagem}</Aviso>}
      <div className="grade-2">
        <Campo rotulo="Meta de calorias diárias (kcal)" required inputMode="decimal" value={meta} onChange={(e) => { setMeta(e.target.value); marcar(); }} />
        <div className="campo">
          <span className="muted">Calorias cadastradas: <strong>{inteiro(total)} kcal</strong> de {inteiro(metaNumero)} kcal</span>
          <BarraProgresso valor={total} maximo={metaNumero} rotulo={`Calorias cadastradas: ${inteiro(total)} de ${inteiro(metaNumero)} kcal`} />
          {total > metaNumero && <span className="erro-campo">As calorias ultrapassam a meta: o plano não poderá ser aprovado.</span>}
        </div>
      </div>
      {refeicoes.map((r, indice) => (
        <div className="refeicao" key={r.chave}>
          <div className="refeicao-cabecalho">
            <span className="refeicao-numero">{indice + 1}</span>
            <strong>{nomeRefeicao(r.horario || "00:00")}</strong>
            <label className="sr-only" htmlFor={`horario-${r.chave}`}>Horário da refeição {indice + 1}</label>
            <input id={`horario-${r.chave}`} className="entrada" type="time" value={r.horario} onChange={(e) => atualizarRefeicao(r.chave, { horario: e.target.value })} />
            <button type="button" className="botao-icone" aria-label={`Remover refeição ${indice + 1}`} disabled={refeicoes.length === 1}
              onClick={() => { setRefeicoes((rs) => rs.filter((x) => x.chave !== r.chave)); marcar(); }}>
              <IconeLixo tamanho={18} />
            </button>
          </div>
          <div className="pilha">
            {r.itens.map((i) => (
              <div className="editor-item" key={i.chave}>
                <input className="entrada" aria-label="Alimento" list={listaSugestoes} placeholder="Digite o alimento (ex.: Arroz integral)"
                  maxLength={100} autoComplete="off" value={i.alimento} onChange={(e) => atualizarItem(r.chave, i.chave, { alimento: e.target.value })} />
                <input className="entrada" aria-label="Calorias da porção (kcal)" inputMode="decimal" placeholder="kcal" value={i.kcal}
                  onChange={(e) => atualizarItem(r.chave, i.chave, { kcal: e.target.value })} />
                <button type="button" className="botao-icone" aria-label="Remover alimento" disabled={r.itens.length === 1}
                  onClick={() => atualizarRefeicao(r.chave, { itens: r.itens.filter((x) => x.chave !== i.chave) })}>
                  <IconeLixo tamanho={18} />
                </button>
              </div>
            ))}
            <button type="button" className="botao-link" disabled={r.itens.length >= 20}
              onClick={() => atualizarRefeicao(r.chave, { itens: [...r.itens, { chave: nova(), alimento: "", kcal: "" }] })}>
              + Adicionar alimento
            </button>
          </div>
        </div>
      ))}
      <div className="linha">
        <button type="button" className="botao botao-secundario" disabled={refeicoes.length >= 8}
          onClick={() => { setRefeicoes((rs) => [...rs, { chave: nova(), horario: proximoHorario(rs[rs.length - 1]?.horario ?? ""), itens: [{ chave: nova(), alimento: "", kcal: "" }] }]); marcar(); }}>
          <IconeMais tamanho={18} /> Adicionar refeição
        </button>
        <span className="muted">Digite qualquer alimento: os novos são cadastrados ao salvar o plano.</span>
      </div>
      <AreaTexto rotulo="Observações profissionais" maxLength={2000} value={obs} onChange={(e) => { setObs(e.target.value); marcar(); }} />
      <div className="linha-entre">
        <span className="muted">{plano ? (plano.aprovado ? "Plano aprovado e visível para o paciente." : "Plano salvo, aguardando aprovação.") : "Plano ainda não salvo."}</span>
        <button type="button" className="botao" onClick={() => void salvar()} disabled={ocupado}>Salvar plano</button>
      </div>
      {plano && !plano.aprovado && !alterado && (
        <div className="cartao cartao-destaque pilha">
          <h3>Aprovar plano</h3>
          <AreaTexto rotulo="Observação para a consulta (opcional)" maxLength={500} value={obsAprovacao} onChange={(e) => setObsAprovacao(e.target.value)} />
          <label className="checkbox">
            <input type="checkbox" checked={revisado} onChange={(e) => setRevisado(e.target.checked)} />
            <span>Revisei o plano alimentar e confirmo que ele está adequado ao objetivo do paciente.</span>
          </label>
          <div className="linha-entre">
            <span className="muted">A aprovação só é concluída se as calorias não ultrapassarem a meta diária.</span>
            <button type="button" className="botao" disabled={!revisado || ocupado} onClick={() => void aprovar()}>Aprovar plano</button>
          </div>
        </div>
      )}
    </div>
  );
}
