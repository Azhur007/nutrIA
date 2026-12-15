import { describe, expect, it } from "vitest";
import { cpfValido, decimal, emailValido, nomeValido, problemasSenha, somenteDigitos, telefoneValido } from "@/lib/validacao";

describe("cpfValido", () => {
  it("aceita CPF válido com e sem máscara", () => {
    expect(cpfValido("529.982.247-25")).toBe(true);
    expect(cpfValido("52998224725")).toBe(true);
  });
  it("rejeita dígito verificador errado, repetidos, tamanho e lixo", () => {
    expect(cpfValido("529.982.247-24")).toBe(false);
    expect(cpfValido("111.111.111-11")).toBe(false);
    expect(cpfValido("1234567890")).toBe(false);
    expect(cpfValido("")).toBe(false);
    expect(cpfValido("abc")).toBe(false);
  });
});

describe("emailValido / telefoneValido / nomeValido", () => {
  it("valida e-mail", () => {
    expect(emailValido("ana@clinica.com.br")).toBe(true);
    expect(emailValido("ana@clinica")).toBe(false);
    expect(emailValido("ana @x.com")).toBe(false);
    expect(emailValido(`${"a".repeat(250)}@x.com`)).toBe(false);
  });
  it("valida telefone com DDD", () => {
    expect(telefoneValido("(11) 91234-5678")).toBe(true);
    expect(telefoneValido("1134567890")).toBe(true);
    expect(telefoneValido("123")).toBe(false);
  });
  it("valida nome e bloqueia marcação HTML", () => {
    expect(nomeValido("Maria José D'Ávila")).toBe(true);
    expect(nomeValido("<script>alert(1)</script>")).toBe(false);
    expect(nomeValido("A")).toBe(false);
    expect(nomeValido("123")).toBe(false);
  });
  it("somenteDigitos", () => {
    expect(somenteDigitos("(11) 9-1234")).toBe("1191234");
  });
});

describe("problemasSenha", () => {
  it("aceita senha forte", () => {
    expect(problemasSenha("Nutria@2026")).toEqual([]);
  });
  it("aponta curta, sem número, sem letra e longa", () => {
    expect(problemasSenha("abc1")).toContain("Use pelo menos 8 caracteres.");
    expect(problemasSenha("somenteletras")).toContain("Combine letras e números.");
    expect(problemasSenha("12345678")).toContain("Combine letras e números.");
    expect(problemasSenha("a1".repeat(40))).toContain("Use no máximo 64 caracteres.");
  });
  it("limita em 72 bytes (bcrypt) mesmo com caracteres multibyte", () => {
    expect(problemasSenha("é1".repeat(30))).toContain("Use no máximo 64 caracteres.");
  });
  it("bloqueia o usuário do e-mail dentro da senha", () => {
    expect(problemasSenha("mariana2026x", "mariana@x.com")).toContain("Não use o seu e-mail na senha.");
  });
});

describe("decimal", () => {
  it("aceita vírgula e ponto", () => {
    expect(decimal("72,4")).toBe(72.4);
    expect(decimal("1.65")).toBe(1.65);
    expect(decimal(" 84 ")).toBe(84);
  });
  it("rejeita formatos inválidos e notação científica", () => {
    for (const v of ["", "abc", "1e3", "-5", "1,234", "12345", "1,2,3", "NaN", "Infinity"]) expect(decimal(v)).toBeNull();
  });
});

import { nomeAlimentoValido, normalizarNome } from "@/lib/validacao";
describe("nome de alimento digitado livremente", () => {
  it("aceita nomes comuns com acentos e pontuação simples", () => {
    for (const n of ["Arroz integral", "Pão d'água", "Iogurte 0% gordura", "Castanha-do-pará", "Suco (laranja)", "Whey 1/2 dose"]) expect(nomeAlimentoValido(n)).toBe(true);
  });
  it("recusa vazio, só pontuação, HTML e nomes longos", () => {
    for (const n of ["", "   ", "---", "<script>alert(1)</script>", "a".repeat(101), "arroz; drop table"]) expect(nomeAlimentoValido(n)).toBe(false);
  });
  it("normaliza espaços", () => {
    expect(normalizarNome("  Cuscuz   nordestino ")).toBe("Cuscuz nordestino");
  });
});
