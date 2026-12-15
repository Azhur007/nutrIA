export interface ComandoVoz {
  padrao: RegExp;
  destino: string;
}

export const COMANDOS_PACIENTE: ComandoVoz[] = [
  { padrao: /\b(in[ií]cio|home|p[aá]gina inicial)\b/i, destino: "/paciente" },
  { padrao: /\bplano\b/i, destino: "/paciente/plano" },
  { padrao: /\b(foto|fotos|medida|medidas|registr\w*)\b/i, destino: "/paciente/registro" },
  { padrao: /\bevolu\w*\b/i, destino: "/paciente/evolucao" },
  { padrao: /\bnutricionista\b/i, destino: "/paciente/nutricionista" },
  { padrao: /\bperfil\b/i, destino: "/paciente/perfil" },
  { padrao: /\b(sair|encerrar sess[aã]o)\b/i, destino: "sair" },
];

export function interpretar(frase: string, comandos: ComandoVoz[] = COMANDOS_PACIENTE): string | null {
  const texto = frase.trim().slice(0, 200);
  for (const comando of comandos) {
    if (comando.padrao.test(texto)) return comando.destino;
  }
  return null;
}
