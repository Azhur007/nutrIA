"use client";

import type { ReactNode } from "react";
import { Estrutura } from "@/components/Estrutura";
import { IconeCasa, IconeGestao, IconeGrafico, IconePessoas } from "@/components/Icones";
import { ProvedorSessao, useDados } from "@/lib/sessao";
import type { PacienteItem } from "@/lib/tipos";

function AreaProfissional({ children }: { children: ReactNode }) {
  const { dados } = useDados<PacienteItem[]>("/profissional/pacientes");
  return (
    <Estrutura area="Espaço do profissional" raiz="/profissional" papel="Nutricionista"
      trilhaRaiz="Espaço do profissional" motivacional={["Cuidar faz a diferença.", "Cada plano revisado é um passo a mais na jornada do paciente."]}
      menu={[
        { href: "/profissional", rotulo: "Visão geral", icone: <IconeCasa /> },
        { href: "/profissional/pacientes", rotulo: "Meus pacientes", icone: <IconePessoas />, contador: dados?.length },
        { href: "/profissional/acompanhamento", rotulo: "Acompanhamento", icone: <IconeGrafico /> },
        { href: "/profissional/equipe", rotulo: "Gerenciamento", icone: <IconeGestao /> },
      ]}>
      {children}
    </Estrutura>
  );
}

export default function LayoutProfissional({ children }: { children: ReactNode }) {
  return (
    <ProvedorSessao perfil="profissional">
      <AreaProfissional>{children}</AreaProfissional>
    </ProvedorSessao>
  );
}
