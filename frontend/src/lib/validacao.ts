export function somenteDigitos(valor: string): string {
  return valor.replace(/\D/g, "");
}

export function cpfValido(valor: string): boolean {
  const cpf = somenteDigitos(valor);
  if (!/^[0-9]{11}$/.test(cpf) || /^(\d)\1{10}$/.test(cpf)) return false;
  const d = cpf.split("").map(Number);
  const digito = (tamanho: number) => {
    let soma = 0;
    for (let i = 0; i < tamanho; i++) soma += (d[i] ?? 0) * (tamanho + 1 - i);
    const resto = (soma * 10) % 11;
    return resto === 10 ? 0 : resto;
  };
  return d[9] === digito(9) && d[10] === digito(10);
}

export function emailValido(valor: string): boolean {
  return valor.length <= 254 && /^[^\s@]+@[^\s@]+\.[^\s@]{2,}$/.test(valor.trim());
}

export function telefoneValido(valor: string): boolean {
  return /^[0-9]{10,11}$/.test(somenteDigitos(valor));
}

export function nomeValido(valor: string): boolean {
  return /^[\p{L}][\p{L} .'-]{1,149}$/u.test(valor.trim());
}

export function problemasSenha(senha: string, email?: string): string[] {
  const problemas: string[] = [];
  if (senha.length < 8) problemas.push("Use pelo menos 8 caracteres.");
  if (senha.length > 64 || new TextEncoder().encode(senha).length > 72) problemas.push("Use no máximo 64 caracteres.");
  if (!/\p{L}/u.test(senha) || !/\p{N}/u.test(senha)) problemas.push("Combine letras e números.");
  const usuario = email?.toLowerCase().split("@")[0] ?? "";
  if (usuario.length >= 4 && senha.toLowerCase().includes(usuario)) problemas.push("Não use o seu e-mail na senha.");
  return problemas;
}

export function decimal(valor: string): number | null {
  const normalizado = valor.trim().replace(",", ".");
  if (!/^[0-9]{1,4}(\.[0-9]{1,2})?$/.test(normalizado)) return null;
  return Number(normalizado);
}

export function normalizarNome(nome: string): string {
  return nome.trim().replace(/\s+/g, " ");
}

const NOME_ALIMENTO = /^(?=.*[\p{L}\p{N}])[\p{L}\p{N} ,.()/%'-]+$/u;

export function nomeAlimentoValido(nome: string): boolean {
  const n = normalizarNome(nome);
  return n.length > 0 && n.length <= 100 && NOME_ALIMENTO.test(n);
}
