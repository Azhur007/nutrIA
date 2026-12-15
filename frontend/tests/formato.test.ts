import { describe, expect, it } from "vitest";
import { data, horario, iniciais, inteiro, nomeRefeicao, numero, primeiroNome, saudacao, sinal } from "@/lib/formato";

describe("formato", () => {
  it("data usa UTC e não desloca o dia", () => {
    expect(data("2026-03-05")).toBe("05/03/2026");
    expect(data("2026-03-05T00:00:00")).toBe("05/03/2026");
    expect(data(null)).toBe("—");
    expect(data("lixo")).toBe("—");
  });
  it("numero, inteiro e sinal", () => {
    expect(numero(72.4)).toBe("72,4");
    expect(numero(null)).toBe("—");
    expect(inteiro(1800)).toMatch(/^1\.?800$/);
    expect(sinal(-2.3)).toBe("-2,3");
    expect(sinal(1.5)).toBe("+1,5");
    expect(sinal(0)).toBe("0,0");
  });
  it("horario, iniciais e primeiroNome", () => {
    expect(horario("07:30:00")).toBe("07:30");
    expect(iniciais("Ana Carolina Silva")).toBe("AS");
    expect(iniciais("  maria ")).toBe("M");
    expect(primeiroNome("Ana Carolina")).toBe("Ana");
  });
  it("saudacao e nomeRefeicao", () => {
    expect(saudacao(new Date(2026, 0, 1, 8))).toBe("Bom dia");
    expect(saudacao(new Date(2026, 0, 1, 14))).toBe("Boa tarde");
    expect(saudacao(new Date(2026, 0, 1, 20))).toBe("Boa noite");
    expect(nomeRefeicao("07:30")).toBe("Café da manhã");
    expect(nomeRefeicao("12:00")).toBe("Almoço");
    expect(nomeRefeicao("19:30")).toBe("Jantar");
  });
});

import { mesComAno } from "@/lib/formato";
describe("mesComAno", () => {
  it("formato curto mês/ano", () => {
    expect(mesComAno("2026-03-15")).toBe("mar/26");
    expect(mesComAno("2025-12-01")).toBe("dez/25");
  });
});

import { proximoHorario } from "@/lib/formato";
describe("proximoHorario", () => {
  it("sugere 3 h depois da refeição anterior, até 22:00", () => {
    expect(proximoHorario("07:30")).toBe("10:30");
    expect(proximoHorario("19:30:00")).toBe("22:00");
    expect(proximoHorario("")).toBe("12:00");
    expect(proximoHorario("lixo")).toBe("12:00");
  });
});
