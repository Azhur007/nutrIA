import { data, numero } from "@/lib/formato";
import type { Registro } from "@/lib/tipos";

export function HistoricoRegistros({ registros }: { registros: Registro[] }) {
  if (registros.length === 0) return <p className="vazio">Nenhum registro enviado ainda.</p>;
  return (
    <div className="tabela-rolagem"><table className="tabela">
      <thead>
        <tr>
          <th scope="col">Data</th><th scope="col">Peso (kg)</th><th scope="col">Barriga (cm)</th><th scope="col">Tronco (cm)</th>
          <th scope="col">Braço (cm)</th><th scope="col">Coxa (cm)</th><th scope="col">Fotos</th>
        </tr>
      </thead>
      <tbody>
        {[...registros].reverse().map((r) => (
          <tr key={r.id}>
            <td>{data(r.data)}</td>
            <td>{numero(r.medidas.peso)}</td>
            <td>{numero(r.medidas.barriga)}</td>
            <td>{numero(r.medidas.tronco)}</td>
            <td>{numero(r.medidas.braco)}</td>
            <td>{numero(r.medidas.coxa)}</td>
            <td>{r.fotos.length ? `${r.fotos.length} fotos` : "—"}</td>
          </tr>
        ))}
      </tbody>
    </table></div>
  );
}
