"""Auditoria de segurança caixa-preta da aplicação em execução.

Ataca a aplicação pelo front-end (como faria um navegador ou um invasor), usando os dados de
demonstração do perfil dev. Cada verificação imprime OK ou FALHA; o código de saída é o número de falhas.

Uso:
    pip install -r scripts/auditoria/requirements.txt
    python scripts/auditoria/auditoria_caixa_preta.py --web http://localhost:3000 --api http://localhost:8080 --ia http://localhost:8000

Não rode contra um ambiente de produção: o script cria pacientes, registros e dispara bloqueios por tentativas.
"""

from __future__ import annotations

import argparse
import io
import re
import time
import uuid

import httpx
from PIL import Image

SENHA_DEMO = "Nutria@2026"
ANA = "ana.silva@nutria.com.br"
MARIANA = "mariana@email.com"
LUCAS = "lucas.pereira@email.com"
BEATRIZ = "beatriz.santos@email.com"
ID_PACIENTE_DE_OUTRO_PROFISSIONAL = 11
ID_LUCAS = 4

falhas: list[str] = []
total = 0


def verificar(nome: str, condicao: bool, detalhe: str = "") -> None:
    global total
    total += 1
    if condicao:
        print(f"  OK     {nome}")
    else:
        falhas.append(nome)
        print(f"  FALHA  {nome} {detalhe}")


def secao(titulo: str) -> None:
    print(f"\n== {titulo}")


class Navegador:
    def __init__(self, base: str) -> None:
        self.c = httpx.Client(base_url=base, follow_redirects=False, timeout=30)

    def csrf(self) -> str:
        self.c.get("/api/auth/csrf")
        return self.c.cookies.get("XSRF-TOKEN") or ""

    def enviar(self, metodo: str, caminho: str, **kw) -> httpx.Response:
        cab = dict(kw.pop("headers", {}) or {})
        if metodo != "GET":
            cab.setdefault("X-XSRF-TOKEN", self.csrf())
        return self.c.request(metodo, caminho, headers=cab, **kw)

    def login(self, email: str, senha: str = SENHA_DEMO, perfil: str | None = None) -> httpx.Response:
        corpo = {"email": email, "senha": senha}
        if perfil:
            corpo["perfil"] = perfil
        return self.enviar("POST", "/api/auth/login", json=corpo)


def jpeg(largura: int = 400, altura: int = 600, exif: bool = False) -> bytes:
    img = Image.new("RGB", (largura, altura), (120, 160, 90))
    buf = io.BytesIO()
    if exif:
        dados = Image.Exif()
        dados[0x010F] = "CameraSecreta"
        dados[0x8825] = {2: (23.0, 32.0, 0.0)}
        img.save(buf, "JPEG", exif=dados)
    else:
        img.save(buf, "JPEG")
    return buf.getvalue()


def cpf_aleatorio() -> str:
    import random
    d = [random.randint(0, 9) for _ in range(9)]
    for tamanho in (9, 10):
        soma = sum(v * (tamanho + 1 - i) for i, v in enumerate(d[:tamanho]))
        d.append((soma * 10 % 11) % 10)
    return "".join(map(str, d))


def medidas() -> dict[str, str]:
    return {"altura": "1.65", "peso": "70.5", "tronco": "95", "barriga": "82", "anteBraco": "25",
            "panturrilha": "36", "coxa": "56", "braco": "29"}


def main() -> int:
    ap = argparse.ArgumentParser()
    ap.add_argument("--web", default="http://localhost:3000")
    ap.add_argument("--api", default="http://localhost:8080")
    ap.add_argument("--ia", default="http://localhost:8000")
    a = ap.parse_args()

    secao("Cabeçalhos do front-end")
    r1 = httpx.get(f"{a.web}/login")
    r2 = httpx.get(f"{a.web}/login")
    csp = r1.headers.get("content-security-policy", "")
    n1 = re.search(r"'nonce-([^']+)'", csp)
    n2 = re.search(r"'nonce-([^']+)'", r2.headers.get("content-security-policy", ""))
    verificar("CSP presente com nonce e strict-dynamic", bool(n1) and "'strict-dynamic'" in csp, csp[:120])
    verificar("nonce muda a cada requisição", bool(n1 and n2 and n1.group(1) != n2.group(1)))
    verificar("CSP sem 'unsafe-inline' em script-src", "unsafe-inline" not in (re.search(r"script-src[^;]*", csp) or [""])[0])
    verificar("CSP bloqueia iframe (frame-ancestors 'none')", "frame-ancestors 'none'" in csp)
    verificar("CSP restringe object-src e base-uri", "object-src 'none'" in csp and "base-uri" in csp)
    verificar("X-Frame-Options: DENY", r1.headers.get("x-frame-options", "").upper() == "DENY")
    verificar("X-Content-Type-Options: nosniff", r1.headers.get("x-content-type-options") == "nosniff")
    verificar("Referrer-Policy definida", bool(r1.headers.get("referrer-policy")))
    verificar("sem X-Powered-By", "x-powered-by" not in r1.headers)
    verificar("Cache-Control no-store nas páginas", "no-store" in r1.headers.get("cache-control", ""))
    verificar("nonce aplicado nos <script> da página", n1 is not None and f'nonce="{n1.group(1)}"' in r1.text)

    secao("Acesso sem sessão")
    anon = Navegador(a.web)
    for caminho in ["/api/auth/me", "/api/profissional/pacientes", "/api/paciente/home", "/api/profissional/painel",
                    "/api/paciente/fotos/1", "/api/profissional/alimentos"]:
        r = anon.c.get(caminho)
        verificar(f"GET {caminho} sem login -> 401", r.status_code == 401, str(r.status_code))
    for caminho in ["/actuator/env", "/actuator/heapdump", "/actuator/beans", "/actuator/mappings"]:
        r = httpx.get(a.api + caminho)
        verificar(f"{caminho} não exposto", r.status_code in (401, 403, 404), str(r.status_code))
    rh = httpx.get(a.api + "/actuator/health")
    verificar("/actuator/health sem detalhes internos", rh.status_code == 200 and "components" not in rh.text, rh.text[:80])
    verificar("rota desconhecida negada", anon.c.get("/api/qualquer-coisa").status_code in (401, 403, 404))

    secao("CSRF")
    r = anon.c.post("/api/auth/login", json={"email": ANA, "senha": SENHA_DEMO})
    verificar("login sem token CSRF -> 403", r.status_code == 403, str(r.status_code))
    r = anon.c.post("/api/auth/login", json={"email": ANA, "senha": SENHA_DEMO}, headers={"X-XSRF-TOKEN": "forjado"})
    verificar("login com token CSRF forjado -> 403", r.status_code == 403, str(r.status_code))
    cookie_csrf = anon.csrf()
    externo = httpx.Client(base_url=a.web)
    r = externo.post("/api/auth/login", json={"email": ANA, "senha": SENHA_DEMO}, headers={"X-XSRF-TOKEN": cookie_csrf})
    verificar("token CSRF sem o cookie correspondente -> 403", r.status_code == 403, str(r.status_code))

    secao("Login e enumeração de usuários")
    n = Navegador(a.web)
    t0 = time.perf_counter(); r_errada = n.login(MARIANA, "SenhaErrada123"); t1 = time.perf_counter()
    r_inexistente = n.login(f"ninguem-{uuid.uuid4().hex[:6]}@email.com", "SenhaErrada123"); t2 = time.perf_counter()
    verificar("senha errada -> 401", r_errada.status_code == 401, str(r_errada.status_code))
    verificar("mesma resposta para e-mail inexistente (sem enumeração)",
              r_inexistente.status_code == r_errada.status_code and r_inexistente.json() == r_errada.json(),
              f"{r_errada.text} x {r_inexistente.text}")
    verificar("tempo parecido para e-mail existente e inexistente (BCrypt fictício)",
              abs((t1 - t0) - (t2 - t1)) < 0.25, f"{t1 - t0:.3f}s x {t2 - t1:.3f}s")
    r = n.login(MARIANA, "a" * 100)
    verificar("senha acima de 72 bytes -> 401 (não 500)", r.status_code == 401, str(r.status_code))
    r = n.login("' or 1=1 --", "x")
    verificar("SQL injection no e-mail -> rejeitado sem erro 500", r.status_code in (400, 401), str(r.status_code))
    r = n.login(MARIANA, perfil="profissional")
    verificar("paciente não entra pela área do profissional", r.status_code in (401, 403), str(r.status_code))
    r = n.enviar("POST", "/api/auth/login", content=b"{nao-json", headers={"Content-Type": "application/json"})
    verificar("JSON malformado -> 400 sem stack trace",
              r.status_code == 400 and "Exception" not in r.text and "at br." not in r.text, f"{r.status_code} {r.text[:80]}")

    secao("Sessão")
    ana = Navegador(a.web)
    ana.csrf()
    antes = ana.c.cookies.get("NUTRIA_SESSION")
    r = ana.login(ANA)
    verificar("login da profissional", r.status_code == 200, f"{r.status_code} {r.text[:80]}")
    set_cookie = "; ".join(v for k, v in r.headers.multi_items() if k.lower() == "set-cookie")
    sessao_cookie = next((c for c in r.headers.get_list("set-cookie") if c.startswith("NUTRIA_SESSION=")), "")
    verificar("cookie de sessão HttpOnly", "httponly" in sessao_cookie.lower(), sessao_cookie)
    verificar("cookie de sessão SameSite=Strict", "samesite=strict" in sessao_cookie.lower(), sessao_cookie)
    verificar("ID de sessão novo após login (anti fixation)", ana.c.cookies.get("NUTRIA_SESSION") not in (None, antes))
    verificar("senha nunca volta na resposta", "senha" not in r.text.lower() and "$2a$" not in set_cookie + r.text)

    secao("Autorização e IDOR (profissional)")
    r = ana.c.get(f"/api/profissional/pacientes/{ID_PACIENTE_DE_OUTRO_PROFISSIONAL}")
    verificar("profissional não vê paciente de outro profissional (404)", r.status_code == 404, str(r.status_code))
    r = ana.enviar("PUT", f"/api/profissional/pacientes/{ID_PACIENTE_DE_OUTRO_PROFISSIONAL}/plano",
                   json={"caloriaDiaria": 1800, "refeicoes": []})
    verificar("profissional não edita plano de paciente de outro profissional", r.status_code in (404, 400, 422), str(r.status_code))
    r = ana.enviar("POST", f"/api/profissional/pacientes/{ID_PACIENTE_DE_OUTRO_PROFISSIONAL}/consultas",
                   json={"descricao": "x"})
    verificar("profissional não registra consulta de paciente alheio", r.status_code in (404, 400), str(r.status_code))
    r = ana.c.get("/api/profissional/pacientes/3")
    cpf = r.json().get("cpf", "") if r.status_code == 200 else ""
    verificar("CPF mascarado no detalhe do paciente", r.status_code == 200 and cpf.startswith("***") and cpf.endswith("-**"), cpf)
    for caminho in ["/api/profissional/pacientes/abc", "/api/profissional/pacientes/-1",
                    "/api/profissional/pacientes/99999999999"]:
        r = ana.c.get(caminho)
        verificar(f"ID inválido {caminho} -> 4xx", 400 <= r.status_code < 500, str(r.status_code))
    r = ana.c.get("/api/paciente/home")
    verificar("profissional não acessa área do paciente (403)", r.status_code == 403, str(r.status_code))

    secao("Injeção e validação de entrada")
    r = ana.c.get("/api/profissional/pacientes", params={"busca": "' or 1=1 --"})
    verificar("SQL injection na busca não retorna dados", r.status_code == 200 and r.json() == [], r.text[:80])
    r = ana.c.get("/api/profissional/pacientes", params={"busca": "%"})
    verificar("curinga % na busca é tratado como texto", r.status_code == 200 and r.json() == [], r.text[:80])
    r = ana.c.get("/api/profissional/pacientes", params={"busca": "_"})
    verificar("curinga _ na busca é tratado como texto", r.status_code == 200 and r.json() == [], r.text[:80])
    novo = {"nome": "<script>alert(1)</script>", "cpf": cpf_aleatorio(), "dataNasc": "1990-01-01",
            "email": f"xss{uuid.uuid4().hex[:6]}@email.com", "telefone": "11999998888", "objetivo": "x",
            "peso": 70, "altura": 1.70}
    r = ana.enviar("POST", "/api/profissional/pacientes", json=novo)
    verificar("nome com HTML rejeitado (400)", r.status_code in (400, 422), f"{r.status_code} {r.text[:80]}")
    r = ana.enviar("POST", "/api/profissional/pacientes", json={**novo, "nome": "Teste Auditoria", "cpf": "11111111111"})
    verificar("CPF inválido rejeitado", r.status_code in (400, 422), str(r.status_code))
    r = ana.enviar("POST", "/api/profissional/pacientes", json={**novo, "nome": "Teste Auditoria", "dataNasc": "2999-01-01"})
    verificar("data de nascimento futura rejeitada", r.status_code in (400, 422), str(r.status_code))
    r = ana.enviar("POST", "/api/profissional/pacientes", json={**novo, "nome": "Teste Auditoria", "peso": -5})
    verificar("peso negativo rejeitado", r.status_code in (400, 422), str(r.status_code))
    r = ana.enviar("POST", "/api/profissional/pacientes", json={**novo, "nome": "Teste Auditoria", "email": MARIANA})
    verificar("e-mail duplicado rejeitado sem 500", r.status_code in (409, 422), str(r.status_code))
    r = ana.enviar("POST", "/api/profissional/pacientes", json={**novo, "nome": "A" * 100000})
    verificar("corpo gigante rejeitado sem 500", 400 <= r.status_code < 500, str(r.status_code))
    r = ana.enviar("POST", "/api/profissional/pacientes",
                   json={**novo, "nome": "Teste Auditoria", "cpf": cpf_aleatorio(), "perfil": "profissional", "id": 1,
                         "idProfissional": 2})
    verificar("campos extras (mass assignment) ignorados ou rejeitados", r.status_code in (201, 400, 422), str(r.status_code))
    if r.status_code == 201:
        novo_id = r.json()["id"]
        d = ana.c.get(f"/api/profissional/pacientes/{novo_id}")
        verificar("paciente criado ficou com a profissional logada", d.status_code == 200, str(d.status_code))

    secao("Regra de negócio: aprovação do plano")
    r = ana.enviar("POST", f"/api/profissional/pacientes/{ID_LUCAS}/plano/aprovacao", json={"revisado": True})
    verificar("plano acima da meta não é aprovado", r.status_code == 422, f"{r.status_code} {r.text[:100]}")
    d = ana.c.get(f"/api/profissional/pacientes/{ID_LUCAS}").json()
    plano = d.get("plano") or {}
    verificar("plano do Lucas continua não aprovado (rollback)", plano.get("aprovado") is False, str(plano.get("aprovado")))

    secao("Área do paciente")
    mari = Navegador(a.web)
    r = mari.login(MARIANA)
    verificar("login da paciente", r.status_code == 200, f"{r.status_code} {r.text[:80]}")
    for caminho in ["/api/profissional/painel", "/api/profissional/pacientes", "/api/profissional/pacientes/3",
                    "/api/profissional/equipe", "/api/profissional/alimentos"]:
        r = mari.c.get(caminho)
        verificar(f"paciente bloqueada em {caminho} (403)", r.status_code == 403, str(r.status_code))
    perfil_antes = mari.c.get("/api/paciente/perfil").json()
    r = mari.enviar("PUT", "/api/paciente/perfil", json={
        "nome": perfil_antes["nome"], "telefone": perfil_antes["telefone"], "comandoVoz": True,
        "email": "invasor@evil.com", "cpf": "52998224725", "perfil": "profissional", "idProfissional": 2})
    depois = mari.c.get("/api/paciente/perfil").json()
    verificar("paciente não altera e-mail, CPF ou perfil pelo PUT",
              r.status_code in (200, 204, 400, 422) and depois["email"] == perfil_antes["email"]
              and depois["cpf"] == perfil_antes["cpf"], f"{r.status_code}")
    eu = mari.c.get("/api/auth/me").json()
    verificar("perfil continua paciente", eu.get("perfil") == "paciente", str(eu))

    secao("Upload de fotos")
    falsa = {"fotoFrente": ("f.jpg", b"<?php system($_GET['c']); ?>", "image/jpeg"),
             "fotoLateral": ("l.jpg", jpeg(), "image/jpeg"), "fotoCostas": ("c.jpg", jpeg(), "image/jpeg")}
    r = mari.enviar("POST", "/api/paciente/registros", data={**medidas(), "autorizacao": "true"}, files=falsa)
    verificar("arquivo PHP disfarçado de JPEG rejeitado (422)", r.status_code == 422, f"{r.status_code} {r.text[:80]}")
    svg = {"fotoFrente": ("f.svg", b"<svg onload=alert(1)>", "image/svg+xml"),
           "fotoLateral": ("l.jpg", jpeg(), "image/jpeg"), "fotoCostas": ("c.jpg", jpeg(), "image/jpeg")}
    r = mari.enviar("POST", "/api/paciente/registros", data={**medidas(), "autorizacao": "true"}, files=svg)
    verificar("SVG rejeitado", r.status_code == 422, str(r.status_code))
    grande = {"fotoFrente": ("f.jpg", b"\xff\xd8\xff" + b"0" * (11 * 1024 * 1024), "image/jpeg"),
              "fotoLateral": ("l.jpg", jpeg(), "image/jpeg"), "fotoCostas": ("c.jpg", jpeg(), "image/jpeg")}
    r = mari.enviar("POST", "/api/paciente/registros", data={**medidas(), "autorizacao": "true"}, files=grande)
    verificar("arquivo acima do limite rejeitado (413)", r.status_code in (413, 422), str(r.status_code))
    travessia = {"fotoFrente": ("../../../../etc/passwd", jpeg(), "image/jpeg"),
                 "fotoLateral": ("l.jpg", jpeg(), "image/jpeg"), "fotoCostas": ("c.jpg", jpeg(), "image/jpeg")}
    r = mari.enviar("POST", "/api/paciente/registros", data={**medidas(), "autorizacao": "false"}, files=travessia)
    verificar("fotos sem autorização LGPD rejeitadas", r.status_code in (400, 422), str(r.status_code))

    lucas = Navegador(a.web)
    lucas.login(LUCAS)
    boas = {"fotoFrente": ("../../../../tmp/x.jpg", jpeg(exif=True), "image/jpeg"),
            "fotoLateral": ("l.jpg", jpeg(), "image/jpeg"), "fotoCostas": ("c.jpg", jpeg(), "image/jpeg")}
    r = lucas.enviar("POST", "/api/paciente/registros", data={**medidas(), "autorizacao": "true"}, files=boas)
    verificar("registro válido aceito (nome de arquivo malicioso ignorado)", r.status_code in (200, 201), f"{r.status_code} {r.text[:120]}")
    r2 = lucas.enviar("POST", "/api/paciente/registros", data={**medidas(), "autorizacao": "true"},
                      files={"fotoFrente": ("f.jpg", jpeg(), "image/jpeg"), "fotoLateral": ("l.jpg", jpeg(), "image/jpeg"),
                             "fotoCostas": ("c.jpg", jpeg(), "image/jpeg")})
    verificar("segundo registro no mesmo mês bloqueado", r2.status_code in (409, 422), str(r2.status_code))
    ev = lucas.c.get("/api/paciente/evolucao").json()
    fotos = [f for reg in ev.get("registros", []) for f in reg.get("fotos", [])]
    foto_id = fotos[-1]["id"] if fotos else None
    verificar("fotos do Lucas listadas", foto_id is not None)
    if foto_id:
        rf = lucas.c.get(f"/api/paciente/fotos/{foto_id}")
        verificar("dono baixa a própria foto", rf.status_code == 200 and rf.content[:3] == b"\xff\xd8\xff", str(rf.status_code))
        verificar("foto servida com no-store e nosniff",
                  "no-store" in rf.headers.get("cache-control", "") and rf.headers.get("x-content-type-options") == "nosniff")
        verificar("EXIF removido da foto gravada", b"CameraSecreta" not in rf.content and b"Exif" not in rf.content[:200])
        r = mari.c.get(f"/api/paciente/fotos/{foto_id}")
        verificar("paciente não baixa foto de outro paciente (IDOR -> 404)", r.status_code == 404, str(r.status_code))
        r = ana.c.get(f"/api/profissional/pacientes/{ID_LUCAS}/fotos/{foto_id}")
        verificar("nutricionista responsável vê a foto", r.status_code == 200, str(r.status_code))
        r = ana.c.get(f"/api/profissional/pacientes/3/fotos/{foto_id}")
        verificar("foto não abre por paciente errado na URL", r.status_code == 404, str(r.status_code))
        ricardo = Navegador(a.web)
        ricardo.login("ricardo.mendes@nutria.com.br")
        r = ricardo.c.get(f"/api/profissional/pacientes/{ID_LUCAS}/fotos/{foto_id}")
        verificar("outro nutricionista não vê a foto", r.status_code == 404, str(r.status_code))
    r = mari.c.get("/api/paciente/fotos/..%2f..%2fetc%2fpasswd")
    verificar("travessia de caminho na URL da foto bloqueada", r.status_code in (400, 404), str(r.status_code))

    secao("Força bruta")
    bruto = Navegador(a.web)
    codigos = [bruto.login(BEATRIZ, f"Errada{i}xyz").status_code for i in range(7)]
    verificar("bloqueio após 5 tentativas (429)", 429 in codigos, str(codigos))
    r = bruto.login(BEATRIZ)
    verificar("bloqueio vale até para a senha certa", r.status_code == 429, str(r.status_code))
    rec = [bruto.enviar("POST", "/api/auth/recuperar-senha", json={"email": BEATRIZ}).status_code for _ in range(5)]
    codigos = rec
    verificar("recuperação responde igual mesmo quando limitada (limite silencioso; ver log: no máximo 3 e-mails)",
              len(set(codigos)) == 1 and codigos[0] in (200, 202), str(codigos))
    ip = Navegador(a.web)
    codigos = [ip.login(f"x{i}-{uuid.uuid4().hex[:4]}@email.com", "Errada123",).status_code for i in range(22)]
    verificar("limite por IP com e-mails variados", 429 in codigos, str(codigos[-3:]))
    falsos = [ip.enviar("POST", "/api/auth/login", json={"email": f"y{i}@email.com", "senha": "Errada123"},
                        headers={"X-Forwarded-For": f"203.0.113.{i}"}).status_code for i in range(5)]
    verificar("X-Forwarded-For forjado não burla o limite por IP", all(c == 429 for c in falsos), str(falsos))
    r = Navegador(a.web).enviar("POST", "/api/auth/recuperar-senha", json={"email": "nao-existe@email.com"},
                                headers={"X-Forwarded-For": "198.51.100.7"})
    verificar("recuperação não revela se o e-mail existe", r.status_code == rec[0], str(r.status_code))

    secao("Tokens de primeiro acesso")
    for t in ["nao-e-uuid", str(uuid.uuid4()), "' or 1=1 --"]:
        r = anon.c.get(f"/api/auth/token/{t}")
        verificar(f"token inválido ({t[:12]}) -> 404/400", r.status_code in (400, 404), str(r.status_code))
    r = anon.enviar("POST", "/api/auth/definir-senha", json={"token": str(uuid.uuid4()), "senha": "NovaSenha123", "aceiteTermo": True})
    verificar("definir senha com token falso falha", r.status_code in (400, 404, 422), str(r.status_code))

    secao("Logout")
    sessao_antiga = mari.c.cookies.get("NUTRIA_SESSION")
    mari.enviar("POST", "/api/auth/logout")
    r = httpx.get(f"{a.web}/api/auth/me", cookies={"NUTRIA_SESSION": sessao_antiga or ""})
    verificar("sessão antiga inválida após logout", r.status_code == 401, str(r.status_code))

    secao("Métodos HTTP")
    r = httpx.request("TRACE", f"{a.api}/api/auth/me")
    verificar("TRACE desabilitado", r.status_code in (400, 401, 403, 405), str(r.status_code))
    r = ana.enviar("DELETE", "/api/auth/me")
    verificar("método não mapeado negado", r.status_code in (403, 404, 405), str(r.status_code))

    secao("Serviço de IA")
    corpo = {"altura": 1.65, "peso": 70, "barriga": 82}
    try:
        r = httpx.post(f"{a.ia}/v1/composicao", json=corpo)
        verificar("IA sem chave -> 401", r.status_code == 401, str(r.status_code))
        r = httpx.post(f"{a.ia}/v1/composicao", json=corpo, headers={"X-Chave-Interna": "errada"})
        verificar("IA com chave errada -> 401", r.status_code == 401, str(r.status_code))
        verificar("IA sem documentação pública", httpx.get(f"{a.ia}/docs").status_code == 404)
    except httpx.ConnectError:
        print("  (serviço de IA não acessível daqui: ok no docker-compose, onde ele não expõe porta)")

    print(f"\n{total - len(falhas)}/{total} verificações OK")
    for f in falhas:
        print(f"  - {f}")
    return len(falhas)


if __name__ == "__main__":
    raise SystemExit(main())
