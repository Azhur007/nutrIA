import { describe, expect, it } from "vitest";
import { interpretar } from "@/lib/voz";

describe("interpretar", () => {
  it.each([
    ["abrir meu plano alimentar", "/paciente/plano"],
    ["quero ver minha evolução", "/paciente/evolucao"],
    ["enviar fotos", "/paciente/registro"],
    ["abrir medidas", "/paciente/registro"],
    ["meu nutricionista", "/paciente/nutricionista"],
    ["abrir perfil", "/paciente/perfil"],
    ["voltar para o início", "/paciente"],
    ["sair", "sair"],
    ["encerrar sessão", "sair"],
  ])("%s -> %s", (frase, destino) => {
    expect(interpretar(frase)).toBe(destino);
  });
  it("ignora frases desconhecidas e vazias", () => {
    expect(interpretar("qualquer coisa")).toBeNull();
    expect(interpretar("")).toBeNull();
  });
  it("só devolve rotas internas conhecidas (sem URL externa)", () => {
    const r = interpretar("abrir https://evil.example plano");
    expect(r === null || r.startsWith("/paciente") || r === "sair").toBe(true);
  });
  it("limita o tamanho da frase analisada", () => {
    expect(interpretar(`${"x".repeat(300)} plano`)).toBeNull();
  });
});
