import type { SVGProps } from "react";

type Props = SVGProps<SVGSVGElement> & { tamanho?: number };

function Base({ tamanho = 20, children, ...resto }: Props & { children: React.ReactNode }) {
  return (
    <svg width={tamanho} height={tamanho} viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth={1.8}
      strokeLinecap="round" strokeLinejoin="round" aria-hidden="true" focusable="false" {...resto}>
      {children}
    </svg>
  );
}

export const IconeFolha = (p: Props) => (
  <Base {...p}><path d="M5 19c0-8 5-13 14-14-1 9-6 14-14 14Z" /><path d="M5 19 13 11" /></Base>
);
export const IconeCasa = (p: Props) => (
  <Base {...p}><path d="M4 11 12 4l8 7" /><path d="M6 10v9h12v-9" /></Base>
);
export const IconePessoas = (p: Props) => (
  <Base {...p}><circle cx="9" cy="8" r="3" /><path d="M3 19c0-3 3-5 6-5s6 2 6 5" /><circle cx="17" cy="9" r="2.5" /><path d="M16 14c3 0 5 2 5 4.5" /></Base>
);
export const IconeGrafico = (p: Props) => (
  <Base {...p}><path d="M4 19V5" /><path d="M4 19h16" /><path d="m7 15 4-4 3 3 5-6" /></Base>
);
export const IconeEscudo = (p: Props) => (
  <Base {...p}><path d="M12 3 5 6v6c0 4 3 7 7 9 4-2 7-5 7-9V6l-7-3Z" /><path d="m9 12 2 2 4-4" /></Base>
);
export const IconePrato = (p: Props) => (
  <Base {...p}><circle cx="12" cy="12" r="8" /><circle cx="12" cy="12" r="4" /></Base>
);
export const IconeCamera = (p: Props) => (
  <Base {...p}><path d="M4 8h3l2-2h6l2 2h3v11H4Z" /><circle cx="12" cy="13" r="3.5" /></Base>
);
export const IconeUsuario = (p: Props) => (
  <Base {...p}><circle cx="12" cy="8" r="4" /><path d="M4 20c0-4 4-6 8-6s8 2 8 6" /></Base>
);
export const IconeEstetoscopio = (p: Props) => (
  <Base {...p}><path d="M6 3v5a4 4 0 0 0 8 0V3" /><path d="M10 12v3a5 5 0 0 0 10 0v-2" /><circle cx="20" cy="11" r="2" /></Base>
);
export const IconeSair = (p: Props) => (
  <Base {...p}><path d="M15 4h4v16h-4" /><path d="M10 8l-4 4 4 4" /><path d="M6 12h10" /></Base>
);
export const IconeOlho = (p: Props) => (
  <Base {...p}><path d="M2 12s4-7 10-7 10 7 10 7-4 7-10 7S2 12 2 12Z" /><circle cx="12" cy="12" r="3" /></Base>
);
export const IconeOlhoFechado = (p: Props) => (
  <Base {...p}><path d="M3 3l18 18" /><path d="M10.6 6.1A10 10 0 0 1 12 6c6 0 10 6 10 6a17 17 0 0 1-3 3.5" /><path d="M6.6 6.6C3.8 8.4 2 12 2 12s4 7 10 7a9.6 9.6 0 0 0 4.4-1.1" /></Base>
);
export const IconeSeta = (p: Props) => (
  <Base {...p}><path d="M5 12h14" /><path d="m13 6 6 6-6 6" /></Base>
);
export const IconeChevron = (p: Props) => (
  <Base {...p}><path d="m9 6 6 6-6 6" /></Base>
);
export const IconeLupa = (p: Props) => (
  <Base {...p}><circle cx="11" cy="11" r="6" /><path d="m20 20-4-4" /></Base>
);
export const IconeMais = (p: Props) => (
  <Base {...p}><path d="M12 5v14" /><path d="M5 12h14" /></Base>
);
export const IconeLixo = (p: Props) => (
  <Base {...p}><path d="M4 7h16" /><path d="M10 11v6M14 11v6" /><path d="M6 7l1 13h10l1-13" /><path d="M9 7V4h6v3" /></Base>
);
export const IconeMicrofone = (p: Props) => (
  <Base {...p}><rect x="9" y="3" width="6" height="11" rx="3" /><path d="M5 11a7 7 0 0 0 14 0" /><path d="M12 18v3" /></Base>
);
export const IconeAlerta = (p: Props) => (
  <Base {...p}><path d="M12 3 2 20h20Z" /><path d="M12 10v4" /><path d="M12 17h.01" /></Base>
);
export const IconeGestao = (p: Props) => (
  <Base {...p}><rect x="4" y="4" width="16" height="16" rx="3" /><path d="M8 9h8M8 13h8M8 17h5" /></Base>
);
