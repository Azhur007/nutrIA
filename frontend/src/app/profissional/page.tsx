"use client";

import Link from "next/link";
import { Aviso } from "@/components/Aviso";
import { IconeMais, IconeSeta } from "@/components/Icones";
import { Metrica } from "@/components/Metrica";
import { TabelaPacientes } from "@/components/TabelaPacientes";
import { data, primeiroNome, saudacao } from "@/lib/formato";
import { useDados, useSessao } from "@/lib/sessao";
import type { Painel } from "@/lib/tipos";

export default function VisaoGeral() {
  const { usuario } = useSessao();
  const { dados, erro } = useDados<Painel>("/profissional/painel");
  const dois = (n: number) => String(n).padStart(2, "0");

  return (
    <>
      <div className="cabecalho-pagina">
        <div>
          <p className="eyebrow">Seu cuidado, em um só lugar</p>
          <h1>{saudacao()}, {primeiroNome(usuario.nome)}</h1>
          <p className="subtitulo">Veja como estão seus pacientes e o que precisa da sua atenção hoje.</p>
        </div>
        <Link className="botao" href="/profissional/pacientes?novo=1"><IconeMais tamanho={18} /> Cadastrar paciente</Link>
      </div>
      {erro && <Aviso tipo="erro">{erro}</Aviso>}
      {dados && (
        <>
          <div className="grade-4">
            <Metrica rotulo="Total de pacientes" valor={dois(dados.totalPacientes)} legenda="vinculados a você" destaque />
            <Metrica rotulo="Em acompanhamento" valor={dois(dados.emAcompanhamento)} legenda="com plano aprovado" />
            <Metrica rotulo="Avaliações pendentes" valor={dois(dados.avaliacoesPendentes)} legenda="aguardando sua revisão"
              rodape={<><span>Revisar agora</span><IconeSeta tamanho={16} /></>} />
            <Metrica rotulo="Aguardando envio" valor={dois(dados.aguardandoEnvio)} legenda="sem registro corporal" />
          </div>
          <div className="grade-2">
            <section className="cartao" aria-labelledby="titulo-pacientes">
              <div className="cartao-titulo">
                <h2 id="titulo-pacientes">Seus pacientes</h2>
                <Link href="/profissional/pacientes">Ver todos</Link>
              </div>
              <TabelaPacientes pacientes={dados.pacientes} />
            </section>
            <section className="cartao" aria-labelledby="titulo-atualizacoes">
              <div className="cartao-titulo"><h2 id="titulo-atualizacoes">Últimas atualizações</h2></div>
              {dados.atualizacoes.length === 0 ? (
                <p className="vazio">Sem novidades por enquanto.</p>
              ) : (
                <ul className="timeline">
                  {dados.atualizacoes.map((a, i) => (
                    <li key={`${a.pacienteId}-${a.tipo}-${a.data}-${i}`}>
                      <span className="marcador" />
                      <div>
                        <Link href={`/profissional/pacientes/${a.pacienteId}`}><strong>{a.paciente}</strong></Link>
                        {i === 0 && <span className="selo-novo">NOVO</span>}
                        <div className="muted">
                          {a.tipo === "REGISTRO" ? "Enviou fotos e medidas" : "Consulta registrada"} · {data(a.data)}
                        </div>
                      </div>
                    </li>
                  ))}
                </ul>
              )}
            </section>
          </div>
        </>
      )}
    </>
  );
}
