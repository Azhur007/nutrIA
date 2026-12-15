"""Acessibilidade (axe-core, WCAG 2 A/AA) em 15 páginas e verificação de layout no celular (390 px).

Uso: npm i axe-core@4 (em qualquer pasta) e
    python scripts/auditoria/acessibilidade.py --web http://localhost:3000 --axe node_modules/axe-core/axe.min.js
"""
import argparse, json
from playwright.sync_api import sync_playwright
ap=argparse.ArgumentParser(); ap.add_argument("--web", default="http://localhost:3000"); ap.add_argument("--axe", required=True); ap.add_argument("--chrome", default=None)
args=ap.parse_args()
B=args.web; AXE=open(args.axe).read()
res={}
def auditar(pg, nome):
    pg.add_script_tag(content=AXE)
    r=pg.evaluate("async () => (await axe.run(document, {runOnly:['wcag2a','wcag2aa']})).violations.map(v => ({id:v.id, impacto:v.impact, n:v.nodes.length, alvo:v.nodes.slice(0,2).map(n=>n.target.join(' '))}))")
    res[nome]=r
def entrar(pg, url, email):
    pg.goto(B+url); pg.fill("input[type=email]",email); pg.fill("input[type=password]","Nutria@2026"); pg.click("button[type=submit]"); pg.wait_for_timeout(2500)
with sync_playwright() as p:
    b=p.chromium.launch(executable_path=args.chrome)
    # Desktop a11y (CSP bloqueia script injetado? usa bypass_csp só no teste)
    ctx=b.new_context(viewport={"width":1366,"height":768}, bypass_csp=True); pg=ctx.new_page()
    for u in ["/login","/entrar","/recuperar-senha"]: pg.goto(B+u); pg.wait_for_timeout(800); auditar(pg,u)
    entrar(pg,"/login","ana.silva@nutria.com.br")
    for u in ["/profissional","/profissional/pacientes","/profissional/pacientes/3","/profissional/acompanhamento","/profissional/equipe"]:
        pg.goto(B+u); pg.wait_for_timeout(1500); auditar(pg,u)
    ctx.close()
    ctx=b.new_context(viewport={"width":1366,"height":768}, bypass_csp=True); pg=ctx.new_page(); entrar(pg,"/entrar","mariana@email.com")
    for u in ["/paciente","/paciente/plano","/paciente/registro","/paciente/evolucao","/paciente/nutricionista","/paciente/perfil","/paciente/primeiros-passos"]:
        pg.goto(B+u); pg.wait_for_timeout(1500); auditar(pg,u)
    ctx.close()
    # Celular
    ctx=b.new_context(viewport={"width":390,"height":844}, device_scale_factor=2, is_mobile=True, has_touch=True); pg=ctx.new_page()
    pg.goto(B+"/entrar"); pg.wait_for_timeout(800)
    entrar(pg,"/entrar","juliana.costa@email.com")
    for u in ["/paciente","/paciente/plano","/paciente/registro","/paciente/evolucao"]:
        pg.goto(B+u); pg.wait_for_timeout(1500)
        larg=pg.evaluate("document.documentElement.scrollWidth"); print("celular", u, "largura do conteúdo:", larg, "(tela 390)")
        if larg > 392: res["celular " + u] = [{"id": "overflow-horizontal"}]
    b.close()
total=0
for k,v in res.items():
    if v: print(k, json.dumps(v, ensure_ascii=False)[:400]); total+=len(v)
print("páginas auditadas:", len(res), "| tipos de violação:", total)
raise SystemExit(1 if total else 0)
