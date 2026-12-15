"use client";

import type { ReactNode } from "react";
import { Estrutura } from "@/components/Estrutura";
import { IconeCamera, IconeCasa, IconeEstetoscopio, IconeGrafico, IconePrato, IconeUsuario } from "@/components/Icones";
import { ProvedorSessao } from "@/lib/sessao";

export default function LayoutPaciente({ children }: { children: ReactNode }) {
  return (
    <ProvedorSessao perfil="paciente">
      <Estrutura area="Espaço do paciente" raiz="/paciente" papel="Paciente" trilhaRaiz="Meu espaço"
        motivacional={["Seu ritmo. Sua jornada.", "Pequenos passos todos os dias fazem a diferença."]}
        menu={[
          { href: "/paciente", rotulo: "Minha home", icone: <IconeCasa /> },
          { href: "/paciente/plano", rotulo: "Plano alimentar", icone: <IconePrato /> },
          { href: "/paciente/registro", rotulo: "Fotos e medidas", icone: <IconeCamera /> },
          { href: "/paciente/evolucao", rotulo: "Minha evolução", icone: <IconeGrafico /> },
          { href: "/paciente/nutricionista", rotulo: "Meu nutricionista", icone: <IconeEstetoscopio /> },
          { href: "/paciente/perfil", rotulo: "Meu perfil", icone: <IconeUsuario /> },
          { href: "/paciente/primeiros-passos", rotulo: "Primeiros passos", icone: <IconeSetaChat /> },
        ]}>
        {children}
      </Estrutura>
    </ProvedorSessao>
  );
}

function IconeSetaChat() {
  return (
    <svg width={20} height={20} viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth={1.8} strokeLinecap="round" strokeLinejoin="round" aria-hidden="true">
      <path d="M4 5h16v11H9l-5 4Z" />
    </svg>
  );
}
