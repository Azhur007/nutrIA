"""Extrai todo o SQL usado pelos repositórios Java (jdbc.sql(...)) e executa cada comando
no PostgreSQL com o usuário da aplicação, dentro de uma transação desfeita ao final.

Uso: python3 testar_sql_repositorios.py <pasta src/main/java> "<string de conexão psql>"
Valida sintaxe, nomes de tabelas/colunas, tipos dos parâmetros e permissões do papel nutria_app.
"""
import re
import subprocess
import sys
from pathlib import Path

VALORES = {
    "email": "'mariana@email.com'", "id": "3", "nome": "'Teste'", "senha": "'$2a$12$x'",
    "telefone": "'11999999999'", "perfil": "'paciente'", "voz": "true", "ativo": "true",
    "codigo": "'00000000-0000-4000-8000-000000000000'::uuid", "cpf": "'25276018987'", "usuario": "3",
    "profissional": "1", "nasc": "date '1990-01-01'", "altura": "1.65", "peso": "70.00", "objetivo": "'x'",
    "termo": "''", "padrao": "'%a%'", "paciente": "3", "rotina": "'x'", "restricao": "'x'", "numero": "'12345'",
    "regional": "'CRN-3'", "foto": "1", "tronco": "90", "barriga": "80", "anteBraco": "25", "panturrilha": "35",
    "coxa": "55", "braco": "30", "estimativa": "1", "caminho": "'fotos/x_frente.jpg'", "plano": "1",
    "caloria": "1800.00", "porcao": "150.00", "obs": "'x'", "horario": "time '08:00'", "refeicao": "1", "alimento": "1",
    "dataHora": "timestamp '2026-12-01 10:00'", "observacao": "'x'", "ids": "1, 2",
}


def literais(expr, constantes):
    partes = []
    for m in re.finditer(r'"""\n(.*?)"""|"((?:[^"\\]|\\.)*)"|\b([A-Z_]{3,})\b', expr, re.S):
        if m.group(1) is not None:
            partes.append(m.group(1))
        elif m.group(2) is not None:
            partes.append(m.group(2).encode().decode("unicode_escape"))
        elif m.group(3) in constantes:
            partes.append(constantes[m.group(3)])
    return "".join(partes)


def extrair(arquivo):
    fonte = arquivo.read_text(encoding="utf-8")
    constantes = {}
    for m in re.finditer(r'static final String ([A-Z_]+)\s*=\s*(.*?);\n', fonte, re.S):
        constantes[m.group(1)] = literais(m.group(2), {})
    comandos = []
    for m in re.finditer(r"jdbc\.sql\(", fonte):
        i, nivel = m.end(), 1
        while nivel:
            c = fonte[i]
            if fonte.startswith('"""', i):
                i = fonte.index('"""', i + 3) + 3
                continue
            if c == '"':
                i += 1
                while fonte[i] != '"':
                    i += 2 if fonte[i] == "\\" else 1
            elif c == "(":
                nivel += 1
            elif c == ")":
                nivel -= 1
            i += 1
        comandos.append(literais(fonte[m.end():i - 1], constantes))
    return comandos


def substituir(sql):
    def troca(m):
        nome = m.group(1)
        if nome not in VALORES:
            raise KeyError(nome)
        return VALORES[nome]
    return re.sub(r"(?<!:):([A-Za-z][A-Za-z0-9]*)", troca, sql)


def main():
    pasta, conexao = Path(sys.argv[1]), sys.argv[2]
    total, falhas = 0, 0
    for arquivo in sorted(pasta.rglob("*Repository.java")):
        for sql in extrair(arquivo):
            total += 1
            final = substituir(sql).strip()
            script = "begin;\nexplain " + final + ";\nsavepoint s;\n" + final + ";\nrollback;\n"
            r = subprocess.run(["psql", conexao, "-v", "ON_ERROR_STOP=1", "-q", "-X"], input=script,
                               capture_output=True, text=True)
            ok = r.returncode == 0
            erro = r.stderr.strip().splitlines()[0] if r.stderr.strip() else ""
            restricao = "violates" in erro
            if not ok and not restricao:
                falhas += 1
            estado = "OK " if ok else ("OK*" if restricao else "ERRO")
            print(f"[{estado}] {arquivo.stem}: {' '.join(final.split())[:90]}")
            if erro:
                print("       " + erro)
    print(f"\n{total} comandos SQL testados, {falhas} com erro de sintaxe/estrutura/permissão.")
    sys.exit(1 if falhas else 0)


if __name__ == "__main__":
    main()
