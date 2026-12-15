import { numero } from "@/lib/formato";
import type { Composicao, Foto, Medidas } from "@/lib/tipos";
import { Aviso } from "./Aviso";

const ROTULOS: [keyof Medidas, string, string][] = [
  ["peso", "Peso", "kg"],
  ["altura", "Altura", "m"],
  ["barriga", "Barriga (cintura)", "cm"],
  ["tronco", "Tronco", "cm"],
  ["braco", "Braço", "cm"],
  ["anteBraco", "Antebraço", "cm"],
  ["coxa", "Coxa", "cm"],
  ["panturrilha", "Panturrilha", "cm"],
];

export function GradeMedidas({ medidas }: { medidas: Medidas }) {
  return (
    <div className="medidas">
      {ROTULOS.map(([chave, rotulo, unidade]) => (
        <div className="medida" key={chave}>
          <div className="muted">{rotulo}</div>
          <div className="valor">{numero(medidas[chave], chave === "altura" ? 2 : 1)} <span className="muted">{unidade}</span></div>
        </div>
      ))}
    </div>
  );
}

function Silhueta({ rotulo }: { rotulo: string }) {
  return (
    <svg width="70" height="140" viewBox="0 0 70 140" role="img" aria-label={`Sem foto: ${rotulo}`}>
      <circle cx="35" cy="18" r="13" fill="#cbdeb9" />
      <path d="M14 46c0-8 9-13 21-13s21 5 21 13v40H44v50H26V86H14Z" fill="#cbdeb9" />
    </svg>
  );
}

const POSICOES: Foto["posicao"][] = ["frente", "lateral", "costas"];
const NOMES: Record<string, string> = { frente: "Frente", lateral: "Lateral", costas: "Costas", foto: "Foto" };

export function FotosRegistro({ fotos, urlFoto }: { fotos: Foto[]; urlFoto: (id: number) => string }) {
  return (
    <div className="fotos">
      {POSICOES.map((posicao) => {
        const foto = fotos.find((f) => f.posicao === posicao);
        return (
          <div className="foto-quadro" key={posicao}>
            {foto ? <img src={urlFoto(foto.id)} alt={`Registro fotográfico: ${NOMES[posicao]}`} loading="lazy" /> : <Silhueta rotulo={NOMES[posicao] ?? posicao} />}
            <span className="rotulo-foto">{NOMES[posicao]}</span>
          </div>
        );
      })}
    </div>
  );
}

export function CartaoComposicao({ composicao }: { composicao: Composicao | null }) {
  if (!composicao) return <p className="vazio">A estimativa aparece depois do primeiro registro de medidas.</p>;
  return (
    <div className="pilha">
      <div className="grade-2">
        <div className="medida">
          <div className="muted">IMC</div>
          <div className="valor">{numero(composicao.imc, 1)}</div>
          <div className="muted">{composicao.classificacaoImc}</div>
        </div>
        <div className="medida">
          <div className="muted">Relação cintura/altura</div>
          <div className="valor">{numero(composicao.relacaoCinturaAltura, 2)}</div>
          <div className="muted">{composicao.riscoCinturaAltura}</div>
        </div>
      </div>
      <Aviso>{composicao.aviso}</Aviso>
    </div>
  );
}
