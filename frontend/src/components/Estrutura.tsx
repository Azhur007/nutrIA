"use client";

import Link from "next/link";
import { usePathname } from "next/navigation";
import { useEffect, useRef, useState, type ReactNode } from "react";
import { iniciais } from "@/lib/formato";
import { useSessao } from "@/lib/sessao";
import { AlterarSenha } from "./AlterarSenha";
import { BotaoVoz } from "./BotaoVoz";
import { IconeSair } from "./Icones";
import { Marca } from "./Marca";

export interface ItemMenu {
  href: string;
  rotulo: string;
  icone: ReactNode;
  contador?: number;
}

interface EstruturaProps {
  area: string;
  raiz: string;
  menu: ItemMenu[];
  motivacional: [string, string];
  papel: string;
  trilhaRaiz: string;
  children: ReactNode;
}

export function Estrutura({ area, raiz, menu, motivacional, papel, trilhaRaiz, children }: EstruturaProps) {
  const caminho = usePathname();
  const { usuario, sair } = useSessao();
  const [senhaAberta, setSenhaAberta] = useState(false);
  const ativo = (href: string) => (href === raiz ? caminho === raiz : caminho === href || caminho.startsWith(`${href}/`));
  const atual = menu.find((m) => ativo(m.href));
  const refMenu = useRef<HTMLElement>(null);

  useEffect(() => {
    refMenu.current?.querySelector('a[aria-current="page"]')?.scrollIntoView({ block: "nearest", inline: "center" });
  }, [caminho]);

  return (
    <div className="estrutura">
      <aside className="lateral" aria-label="Menu principal">
        <Marca destino={raiz} />
        <div className="rotulo-area">{area}</div>
        <nav className="menu" ref={refMenu}>
          {menu.map((item) => (
            <Link key={item.href} href={item.href} aria-current={ativo(item.href) ? "page" : undefined}>
              {item.icone}
              <span>{item.rotulo}</span>
              {item.contador !== undefined && <span className="contador">{item.contador}</span>}
            </Link>
          ))}
        </nav>
        <div className="cartao-motivacional">
          <strong>{motivacional[0]}</strong>
          {motivacional[1]}
        </div>
        <button type="button" className="link-claro" onClick={() => setSenhaAberta(true)}>Alterar senha</button>
        <div className="rodape">
          <span className="avatar">{iniciais(usuario.nome)}</span>
          <div>
            <div className="nome">{usuario.nome}</div>
            <div className="papel">{papel}</div>
          </div>
          <button type="button" className="botao-icone" onClick={() => void sair()} aria-label="Sair">
            <IconeSair />
          </button>
        </div>
      </aside>
      <div className="principal">
        <header className="topo-barra">
          <div className="trilha">
            {trilhaRaiz} › <strong>{atual?.rotulo ?? ""}</strong>
          </div>
          <div className="direita">
            {usuario.comandoVoz && <BotaoVoz aoSair={() => void sair()} />}
            <span className="sessao-segura">Sessão segura</span>
            <span className="avatar">{iniciais(usuario.nome)}</span>
          </div>
        </header>
        <main className="conteudo-pagina" id="conteudo">{children}</main>
        <footer className="rodape-pagina">
          <span>© {new Date().getFullYear()} nutria. Orientação nutricional com acompanhamento profissional.</span>
          <span>Privacidade e proteção de dados com base nos princípios da LGPD</span>
        </footer>
      </div>
      <AlterarSenha aberto={senhaAberta} aoFechar={() => setSenhaAberta(false)} email={usuario.email} />
    </div>
  );
}
