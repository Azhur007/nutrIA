interface Ponto {
  rotulo: string;
  valor: number;
}

interface GraficoProps {
  pontos: Ponto[];
  unidade: string;
  titulo: string;
  altura?: number;
}

export function GraficoLinha({ pontos, unidade, titulo, altura = 220 }: GraficoProps) {
  const largura = 640;
  const margem = { topo: 16, direita: 16, base: 28, esquerda: 44 };
  if (pontos.length === 0) {
    return <p className="vazio">Ainda não há registros para mostrar.</p>;
  }
  const valores = pontos.map((p) => p.valor);
  const minimo = Math.floor(Math.min(...valores) - 1);
  const maximo = Math.ceil(Math.max(...valores) + 1);
  const faixa = Math.max(maximo - minimo, 1);
  const larguraUtil = largura - margem.esquerda - margem.direita;
  const alturaUtil = altura - margem.topo - margem.base;
  const x = (i: number) => margem.esquerda + (pontos.length === 1 ? larguraUtil / 2 : (i * larguraUtil) / (pontos.length - 1));
  const y = (v: number) => margem.topo + alturaUtil - ((v - minimo) / faixa) * alturaUtil;
  const linha = pontos.map((p, i) => `${i === 0 ? "M" : "L"}${x(i).toFixed(1)},${y(p.valor).toFixed(1)}`).join(" ");
  const area = `${linha} L${x(pontos.length - 1).toFixed(1)},${margem.topo + alturaUtil} L${x(0).toFixed(1)},${margem.topo + alturaUtil} Z`;
  const marcas = [minimo, minimo + faixa / 2, maximo];
  const descricao = pontos.map((p) => `${p.rotulo}: ${p.valor.toLocaleString("pt-BR")} ${unidade}`).join("; ");
  return (
    <svg className="grafico" viewBox={`0 0 ${largura} ${altura}`} role="img" aria-label={`${titulo}. ${descricao}`}>
      <defs>
        <linearGradient id="grad-area" x1="0" x2="0" y1="0" y2="1">
          <stop offset="0%" stopColor="#467a39" stopOpacity="0.25" />
          <stop offset="100%" stopColor="#467a39" stopOpacity="0" />
        </linearGradient>
      </defs>
      {marcas.map((m) => (
        <g key={m}>
          <line x1={margem.esquerda} x2={largura - margem.direita} y1={y(m)} y2={y(m)} stroke="#e3ebdc" />
          <text x={margem.esquerda - 8} y={y(m) + 4} textAnchor="end" fontSize="11" fill="#6b7c70">
            {m.toLocaleString("pt-BR", { maximumFractionDigits: 1 })}
          </text>
        </g>
      ))}
      <path d={area} fill="url(#grad-area)" />
      <path d={linha} fill="none" stroke="#467a39" strokeWidth="2.5" />
      {pontos.map((p, i) => (
        <g key={`${p.rotulo}-${i}`}>
          <circle cx={x(i)} cy={y(p.valor)} r="4.5" fill="#ffffff" stroke="#467a39" strokeWidth="2" />
          {(pontos.length <= 7 || i % 2 === (pontos.length - 1) % 2) && (
            <text x={x(i)} y={altura - 8} textAnchor="middle" fontSize="11" fill="#6b7c70">{p.rotulo}</text>
          )}
        </g>
      ))}
    </svg>
  );
}

export function BarraProgresso({ valor, maximo, rotulo }: { valor: number; maximo: number; rotulo: string }) {
  const proporcao = maximo > 0 ? Math.min(valor / maximo, 1) : 0;
  const acima = valor > maximo;
  return (
    <svg className="barra-progresso" viewBox="0 0 100 10" preserveAspectRatio="none" role="img" aria-label={rotulo}>
      <rect x="0" y="0" width="100" height="10" rx="5" fill="#e3ebdc" />
      <rect x="0" y="0" width={(proporcao * 100).toFixed(2)} height="10" rx="5" fill={acima ? "#b3261e" : "#467a39"} />
    </svg>
  );
}
