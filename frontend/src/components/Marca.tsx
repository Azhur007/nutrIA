import Link from "next/link";
import { IconeFolha } from "./Icones";

export function Marca({ destino = "/" }: { destino?: string }) {
  return (
    <Link href={destino} className="marca" aria-label="nutria, página inicial">
      <span className="marca-icone"><IconeFolha tamanho={20} /></span>
      <span>nutria<span className="ponto">.</span></span>
    </Link>
  );
}
