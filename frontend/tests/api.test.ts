import { afterEach, beforeEach, describe, expect, it, vi } from "vitest";
import { api, ApiError, idSeguro, lerCookie } from "@/lib/api";

function resposta(status: number, corpo?: unknown): Response {
  return new Response(corpo === undefined ? "" : JSON.stringify(corpo), { status });
}

describe("api", () => {
  const fetchMock = vi.fn();
  beforeEach(() => {
    vi.stubGlobal("fetch", fetchMock);
    document.cookie = "XSRF-TOKEN=; expires=Thu, 01 Jan 1970 00:00:00 GMT; path=/";
    fetchMock.mockReset();
  });
  afterEach(() => vi.unstubAllGlobals());

  it("rejeita caminhos fora do padrão sem chamar a rede", async () => {
    for (const c of ["https://evil.com/x", "//evil.com", "/../etc/passwd", "/a b", "/a\\b", "api/x", "/x#frag", "/a/%2e%2e/b", "/a%2Fb"]) {
      await expect(api(c)).rejects.toMatchObject({ status: 400 });
    }
    expect(fetchMock).not.toHaveBeenCalled();
  });

  it("GET não envia token CSRF e usa redirect=error, sem cache e mesma origem", async () => {
    fetchMock.mockResolvedValueOnce(resposta(200, { ok: true }));
    await expect(api("/auth/me")).resolves.toEqual({ ok: true });
    const [url, init] = fetchMock.mock.calls[0] as [string, RequestInit];
    expect(url).toBe("/api/auth/me");
    expect(init.redirect).toBe("error");
    expect(init.cache).toBe("no-store");
    expect(init.credentials).toBe("same-origin");
    expect((init.headers as Record<string, string>)["X-XSRF-TOKEN"]).toBeUndefined();
  });

  it("POST busca o token CSRF e o envia no cabeçalho", async () => {
    fetchMock.mockImplementation((url: string) => {
      if (url === "/api/auth/csrf") {
        document.cookie = "XSRF-TOKEN=tok123; path=/";
        return Promise.resolve(resposta(200));
      }
      return Promise.resolve(resposta(200, { id: 1 }));
    });
    await api("/auth/logout", { metodo: "POST" });
    const chamada = fetchMock.mock.calls.find((c) => c[0] === "/api/auth/logout") as [string, RequestInit];
    expect((chamada[1].headers as Record<string, string>)["X-XSRF-TOKEN"]).toBe("tok123");
  });

  it("repete uma vez com token novo após 403 em método de escrita", async () => {
    let n = 0;
    fetchMock.mockImplementation((url: string) => {
      if (url === "/api/auth/csrf") {
        document.cookie = `XSRF-TOKEN=t${++n}; path=/`;
        return Promise.resolve(resposta(200));
      }
      return Promise.resolve(n < 2 ? resposta(403, {}) : resposta(200, { ok: 1 }));
    });
    await expect(api("/x", { metodo: "PUT", corpo: { a: 1 } })).resolves.toEqual({ ok: 1 });
  });

  it("transforma erro da API em ApiError com mensagem e campos, sem vazar o corpo bruto", async () => {
    fetchMock.mockResolvedValueOnce(resposta(422, { mensagem: "Dados inválidos.", campos: { cpf: "CPF inválido." } }));
    const erro = await api("/x").catch((e: unknown) => e);
    expect(erro).toBeInstanceOf(ApiError);
    expect(erro).toMatchObject({ status: 422, message: "Dados inválidos.", campos: { cpf: "CPF inválido." } });
  });

  it("usa mensagem padrão quando o corpo não é JSON", async () => {
    fetchMock.mockResolvedValueOnce(new Response("<html>stack trace</html>", { status: 500 }));
    const erro = (await api("/x").catch((e: unknown) => e)) as ApiError;
    expect(erro.message).not.toContain("stack");
    expect(erro.status).toBe(500);
  });

  it("mensagens padrão por status", async () => {
    for (const [s, trecho] of [[401, "login"], [404, "Não encontrado"], [429, "Muitas tentativas"]] as const) {
      fetchMock.mockResolvedValueOnce(resposta(s));
      const e = (await api("/x").catch((x: unknown) => x)) as ApiError;
      expect(e.message).toContain(trecho);
    }
  });
});

describe("idSeguro / lerCookie", () => {
  it("aceita apenas inteiros curtos", () => {
    expect(idSeguro("12")).toBe(12);
    for (const v of ["", "-1", "1.5", "abc", "1; drop", "1234567890", undefined]) expect(idSeguro(v)).toBeNull();
    expect(idSeguro(["7", "8"])).toBe(7);
  });
  it("lerCookie decodifica e devolve undefined se ausente", () => {
    document.cookie = "teste=a%20b; path=/";
    expect(lerCookie("teste")).toBe("a b");
    expect(lerCookie("inexistente")).toBeUndefined();
  });
});
