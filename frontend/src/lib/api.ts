export class ApiError extends Error {
  readonly status: number;
  readonly campos: Record<string, string>;

  constructor(status: number, mensagem: string, campos: Record<string, string> = {}) {
    super(mensagem);
    this.name = "ApiError";
    this.status = status;
    this.campos = campos;
  }
}

type Metodo = "GET" | "POST" | "PUT" | "DELETE";

interface Opcoes {
  metodo?: Metodo;
  corpo?: unknown;
  formulario?: FormData;
}

const CAMINHO_SEGURO = /^\/[A-Za-z0-9\-/_?=&.%]*$/;

export function lerCookie(nome: string): string | undefined {
  if (typeof document === "undefined") return undefined;
  const par = document.cookie.split("; ").find((c) => c.startsWith(`${nome}=`));
  return par ? decodeURIComponent(par.slice(nome.length + 1)) : undefined;
}

async function garantirTokenCsrf(forcar = false): Promise<string | undefined> {
  if (forcar || !lerCookie("XSRF-TOKEN")) {
    await fetch("/api/auth/csrf", { credentials: "same-origin", cache: "no-store" });
  }
  return lerCookie("XSRF-TOKEN");
}

async function executar(caminho: string, opcoes: Opcoes, novaTentativa: boolean): Promise<Response> {
  const metodo = opcoes.metodo ?? "GET";
  const cabecalhos: Record<string, string> = { Accept: "application/json" };
  let corpo: BodyInit | undefined;
  if (metodo !== "GET") {
    const token = await garantirTokenCsrf(novaTentativa);
    if (token) cabecalhos["X-XSRF-TOKEN"] = token;
  }
  if (opcoes.formulario) {
    corpo = opcoes.formulario;
  } else if (opcoes.corpo !== undefined) {
    cabecalhos["Content-Type"] = "application/json";
    corpo = JSON.stringify(opcoes.corpo);
  }
  return fetch(`/api${caminho}`, {
    method: metodo,
    headers: cabecalhos,
    body: corpo,
    credentials: "same-origin",
    cache: "no-store",
    redirect: "error",
  });
}

export async function api<T>(caminho: string, opcoes: Opcoes = {}): Promise<T> {
  const parteCaminho = caminho.split("?")[0] ?? "";
  if (!CAMINHO_SEGURO.test(caminho) || parteCaminho.includes("..") || parteCaminho.includes("//") || /%(2e|2f|5c)/i.test(parteCaminho)) {
    throw new ApiError(400, "Caminho inválido.");
  }
  let resposta = await executar(caminho, opcoes, false);
  if (resposta.status === 403 && (opcoes.metodo ?? "GET") !== "GET") {
    resposta = await executar(caminho, opcoes, true);
  }
  const texto = await resposta.text();
  let dados: unknown = undefined;
  if (texto) {
    try {
      dados = JSON.parse(texto);
    } catch {
      dados = undefined;
    }
  }
  if (!resposta.ok) {
    const erro = (dados ?? {}) as { mensagem?: string; campos?: Record<string, string> };
    throw new ApiError(resposta.status, erro.mensagem ?? mensagemPadrao(resposta.status), erro.campos ?? {});
  }
  return dados as T;
}

function mensagemPadrao(status: number): string {
  if (status === 401) return "Faça login para continuar.";
  if (status === 403) return "Acesso negado.";
  if (status === 404) return "Não encontrado.";
  if (status === 413) return "Arquivo maior que o permitido.";
  if (status === 429) return "Muitas tentativas. Aguarde alguns minutos.";
  return "Não foi possível concluir a operação. Tente novamente.";
}

export function idSeguro(valor: string | string[] | undefined): number | null {
  const texto = Array.isArray(valor) ? valor[0] : valor;
  if (!texto || !/^[0-9]{1,9}$/.test(texto)) return null;
  return Number(texto);
}
