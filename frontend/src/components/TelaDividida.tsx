import Link from "next/link";
import type { ReactNode } from "react";
import { Marca } from "./Marca";

interface Props {
  slogan: [string, string, string?];
  linkTopo?: { href: string; texto: string };
  children: ReactNode;
}

export function TelaDividida({ slogan, linkTopo, children }: Props) {
  return (
    <main className="dividida">
      <section className="dividida-lado" aria-hidden="false">
        <Marca destino="/" />
        <p className="slogan">
          <span>{slogan[0]}</span>
          <span>{slogan[1]}</span>
          {slogan[2] && <span className="clara">{slogan[2]}</span>}
        </p>
        <svg className="decoracao" width="420" height="420" viewBox="0 0 200 200" aria-hidden="true">
          <path d="M20 180C20 90 80 30 180 20c-10 100-70 160-160 160Z" fill="none" stroke="#ffffff" strokeWidth="2" />
          <path d="M20 180 120 80" stroke="#ffffff" strokeWidth="2" />
          <path d="M0 120c60-10 120 10 200-40" fill="none" stroke="#cbdeb9" strokeWidth="2" />
        </svg>
        <p className="rodape-lado">Orientação nutricional com acompanhamento profissional.</p>
      </section>
      <section className="dividida-form">
        {linkTopo && (
          <div className="topo">
            <Link href={linkTopo.href}>{linkTopo.texto}</Link>
          </div>
        )}
        <div className="conteudo">{children}</div>
      </section>
    </main>
  );
}
