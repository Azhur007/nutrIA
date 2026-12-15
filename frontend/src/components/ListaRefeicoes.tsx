import { horario, inteiro, nomeRefeicao } from "@/lib/formato";
import type { RefeicaoPlano } from "@/lib/tipos";

export function ListaRefeicoes({ refeicoes }: { refeicoes: RefeicaoPlano[] }) {
  return (
    <div className="pilha">
      {refeicoes.map((r) => (
        <article className="refeicao" key={r.id}>
          <div className="refeicao-cabecalho">
            <span className="refeicao-numero">{r.ordem}</span>
            <div>
              <h3>{nomeRefeicao(r.horario)}</h3>
              <span className="muted">{horario(r.horario)} · {inteiro(r.totalCalorias)} kcal</span>
            </div>
          </div>
          <ul className="itens">
            {r.itens.map((i) => (
              <li key={i.alimentoId}><span>{i.alimento}</span><span className="muted">{inteiro(i.caloriaPorcao)} kcal</span></li>
            ))}
          </ul>
        </article>
      ))}
    </div>
  );
}
