const datas = new Intl.DateTimeFormat("pt-BR", { timeZone: "UTC" });
const mesAno = new Intl.DateTimeFormat("pt-BR", { month: "short", year: "2-digit", timeZone: "UTC" });
const mesCurto = new Intl.DateTimeFormat("pt-BR", { month: "short", timeZone: "UTC" });
const dataHora = new Intl.DateTimeFormat("pt-BR", { dateStyle: "short", timeStyle: "short" });

export function data(iso: string | null | undefined): string {
  if (!iso) return "—";
  const d = new Date(`${iso.slice(0, 10)}T00:00:00Z`);
  return Number.isNaN(d.getTime()) ? "—" : datas.format(d);
}

export function mes(iso: string): string {
  const d = new Date(`${iso.slice(0, 10)}T00:00:00Z`);
  return mesCurto.format(d).replace(".", "");
}

export function mesComAno(iso: string): string {
  const d = new Date(`${iso.slice(0, 10)}T00:00:00Z`);
  const partes = mesAno.formatToParts(d);
  const m = partes.find((p) => p.type === "month")?.value.replace(".", "") ?? "";
  const a = partes.find((p) => p.type === "year")?.value ?? "";
  return `${m}/${a}`;
}

export function dataEHora(iso: string): string {
  const d = new Date(iso);
  return Number.isNaN(d.getTime()) ? "—" : dataHora.format(d);
}

export function numero(valor: number | null | undefined, casas = 1): string {
  if (valor === null || valor === undefined || Number.isNaN(Number(valor))) return "—";
  return Number(valor).toLocaleString("pt-BR", { minimumFractionDigits: casas, maximumFractionDigits: casas });
}

export function inteiro(valor: number | null | undefined): string {
  if (valor === null || valor === undefined) return "—";
  return Math.round(Number(valor)).toLocaleString("pt-BR");
}

export function sinal(valor: number | null | undefined, casas = 1): string {
  if (valor === null || valor === undefined) return "—";
  const v = Number(valor);
  return `${v > 0 ? "+" : ""}${numero(v, casas)}`;
}

export function horario(valor: string): string {
  return valor.slice(0, 5);
}

export function iniciais(nome: string): string {
  const partes = nome.trim().split(/\s+/).filter(Boolean);
  const primeira = partes[0]?.[0] ?? "";
  const ultima = partes.length > 1 ? partes[partes.length - 1]?.[0] ?? "" : "";
  return (primeira + ultima).toUpperCase();
}

export function primeiroNome(nome: string): string {
  return nome.trim().split(/\s+/)[0] ?? nome;
}

export function saudacao(agora = new Date()): string {
  const h = agora.getHours();
  if (h < 12) return "Bom dia";
  if (h < 18) return "Boa tarde";
  return "Boa noite";
}

export function nomeRefeicao(horarioRefeicao: string): string {
  const h = Number(horarioRefeicao.slice(0, 2));
  if (h < 9) return "Café da manhã";
  if (h < 11) return "Lanche da manhã";
  if (h < 15) return "Almoço";
  if (h < 18) return "Lanche da tarde";
  if (h < 22) return "Jantar";
  return "Ceia";
}

export const STATUS_PACIENTE: Record<string, { rotulo: string; classe: string }> = {
  AGUARDANDO_ENVIO: { rotulo: "Aguardando envio", classe: "pilula-aguardando" },
  AVALIACAO_PENDENTE: { rotulo: "Avaliação pendente", classe: "pilula-pendente" },
  EM_ACOMPANHAMENTO: { rotulo: "Em acompanhamento", classe: "pilula-acompanhamento" },
};

export function proximoHorario(anterior: string, intervaloHoras = 3): string {
  const m = /^([01]\d|2[0-3]):([0-5]\d)/.exec(anterior);
  if (!m) return "12:00";
  const minutos = Math.min(Number(m[1]) * 60 + Number(m[2]) + intervaloHoras * 60, 22 * 60);
  return `${String(Math.floor(minutos / 60)).padStart(2, "0")}:${String(minutos % 60).padStart(2, "0")}`;
}
