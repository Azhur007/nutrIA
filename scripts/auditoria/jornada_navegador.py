"""Jornada completa no navegador (Playwright + Chrome), com a aplicação rodando no perfil dev.

Nutricionista cadastra paciente -> paciente cria senha (termo LGPD) -> primeiros passos ->
nutricionista monta e aprova o plano -> paciente vê o plano.

Uso:
    pip install -r scripts/auditoria/requirements.txt && playwright install chromium
    python scripts/auditoria/jornada_navegador.py --web http://localhost:3000 --log-api caminho/do/log-da-api.log
O link de primeiro acesso é lido do log da API (no perfil dev os e-mails são escritos no log).
Rode com o banco recém-criado: nomes de pacientes repetidos de execuções anteriores confundem o teste.
"""
import argparse, re, time, random
from playwright.sync_api import sync_playwright, expect
ap=argparse.ArgumentParser(); ap.add_argument("--web", default="http://localhost:3000"); ap.add_argument("--log-api", required=True)
ap.add_argument("--chrome", default=None, help="caminho de um Chrome instalado (opcional)"); ap.add_argument("--ver", action="store_true", help="abre a janela do navegador")
args=ap.parse_args()
B=args.web; erros=[]; passos=[]
def ok(m): passos.append(m); print("OK ", m)
def cpf():
    d=[random.randint(0,9) for _ in range(9)]
    for t in (9,10): d.append((sum(v*(t+1-i) for i,v in enumerate(d[:t]))*10%11)%10)
    return "".join(map(str,d))
def pausa(pg,ms=900): pg.wait_for_timeout(ms)
with sync_playwright() as p:
    b=p.chromium.launch(executable_path=args.chrome, headless=not args.ver, slow_mo=120 if args.ver else 0)
    ctx=b.new_context(viewport={"width":1366,"height":768},locale="pt-BR")
    pg=ctx.new_page()
    pg.on("console", lambda m: erros.append(m.text[:200]) if m.type=="error" and "401" not in m.text else None)
    pg.on("pageerror", lambda e: erros.append(str(e)[:200]))
    # 1. profissional
    pg.goto(B+"/login"); pausa(pg,1500)
    pg.click("text=Preencher dados de demonstração"); pausa(pg)
    pg.click("button[type=submit]"); pg.wait_for_url("**/profissional"); pg.wait_for_selector("h1"); pausa(pg,2200); ok("nutricionista entrou e viu a visão geral")
    pg.click("nav >> text=Meus pacientes"); pg.wait_for_selector("table"); pausa(pg,1500)
    pg.fill("input[type=search], input.busca", "mari"); pausa(pg,1500); pg.fill("input[type=search], input.busca", ""); pausa(pg,600); ok("busca de pacientes")
    pg.click("text=Cadastrar paciente"); pausa(pg)
    email=f"carla.{random.randint(1000,9999)}@email.com"
    pg.get_by_label("Nome completo").fill("Carla Nogueira Prado")
    pg.get_by_label("CPF").fill(cpf())
    pg.get_by_label("Data de nascimento").fill("1994-05-20")
    pg.get_by_label("E-mail").fill(email)
    pg.get_by_label("Telefone").fill("11987651234")
    pg.select_option("#objetivo-paciente","Ganho de massa")
    pg.get_by_label("Peso (kg)").fill("58,3"); pg.get_by_label("Altura (m)").fill("1,62"); pausa(pg)
    pg.click("button:has-text('Cadastrar paciente')[type=submit]")
    pg.wait_for_selector("text=Carla Nogueira Prado", timeout=15000); pausa(pg,1800); ok("paciente cadastrada; link de primeiro acesso gerado")
    time.sleep(1)
    log=open(args.log_api, encoding="utf-8", errors="ignore").read()
    token=re.findall(r"definir-senha\?token=([0-9a-f-]{36})", log)[-1]
    # sair
    pg.click("button[aria-label*='Sair'], button[title*='Sair']"); pg.wait_for_url("**/login"); pausa(pg)
    # 2. paciente define senha
    pg.goto(B+"/definir-senha?token="+token); pg.wait_for_selector("text=termo", timeout=10000); pausa(pg,1800)
    pg.get_by_label("Nova senha").fill("fraca"); pg.get_by_label("Confirme a senha").fill("fraca")
    pg.click("button[type=submit]"); pg.wait_for_selector("[role=alert], .aviso-erro, .aviso"); pausa(pg,1500); ok("senha fraca recusada com mensagem")
    pg.get_by_label("Nova senha").fill("Carla#Prado2026"); pg.get_by_label("Confirme a senha").fill("Carla#Prado2026")
    pg.click("button[type=submit]"); pausa(pg)
    assert pg.locator("text=Para continuar").count()>0; ok("sem aceitar o termo LGPD não avança")
    pg.check("input[type=checkbox]"); pg.click("button[type=submit]"); pausa(pg,1800)
    pg.goto(B+"/definir-senha?token="+token); pg.wait_for_selector("text=inválido", timeout=10000); pausa(pg,1200); ok("link de primeiro acesso não pode ser reutilizado")
    pg.goto(B+"/entrar"); pg.fill("input[type=email]",email); pg.fill("input[type=password]","Carla#Prado2026"); pg.click("button[type=submit]")
    pg.wait_for_url("**/paciente"); pg.wait_for_selector("h1"); pausa(pg,2200); ok("paciente entrou; plano ainda em preparo")
    pg.click("nav >> text=Primeiros passos"); pg.wait_for_selector(".bolha"); pausa(pg)
    for v in ["1994-05-20","1,62","58,3","Trabalho em home office e treino musculação 4x por semana","Não como camarão"]:
        pg.locator("form input.entrada").fill(v); pausa(pg,500); pg.click("form button[type=submit]"); pausa(pg,700)
    pg.click("button:has-text('Ganho de massa')"); pg.wait_for_url("**/paciente"); pausa(pg,1500); ok("primeiros passos (onboarding em formato de chat) concluídos")
    pg.click("button[aria-label*='Sair'], button[title*='Sair']"); pg.wait_for_url("**/entrar"); pausa(pg)
    # 3. nutricionista monta e aprova o plano
    pg.goto(B+"/login"); pg.click("text=Preencher dados de demonstração"); pg.click("button[type=submit]"); pg.wait_for_url("**/profissional")
    pg.click("nav >> text=Meus pacientes"); pg.wait_for_selector("text=Carla Nogueira Prado"); pg.click("text=Carla Nogueira Prado")
    pg.wait_for_selector("text=Plano alimentar"); pausa(pg,1500)
    pg.get_by_label("Meta de calorias diárias (kcal)").fill("2200")
    pg.locator("input[aria-label=Alimento]").first.fill("Tapioca com coco"); pg.locator("input[aria-label='Calorias da porção (kcal)']").first.fill("320"); pausa(pg)
    pg.click("text=Adicionar alimento"); pg.locator("input[aria-label=Alimento]").nth(1).fill("Ovo mexido"); pg.locator("input[aria-label='Calorias da porção (kcal)']").nth(1).fill("180"); pausa(pg)
    pg.click("button:has-text('Adicionar refeição')"); pausa(pg,500)
    pg.locator("input[aria-label=Alimento]").nth(2).fill("Frango grelhado com legumes"); pg.locator("input[aria-label='Calorias da porção (kcal)']").nth(2).fill("450")
    pg.get_by_label("Observações profissionais").fill("Aumentar proteína nos dias de treino."); pausa(pg)
    pg.click("text=Salvar plano")
    pg.wait_for_selector("text=Aprovar plano", timeout=10000); pausa(pg,1200); ok("plano alimentar montado e salvo")
    pg.locator(".cartao-destaque input[type=checkbox]").check(); pausa(pg)
    pg.click("button:has-text('Aprovar plano')"); pg.wait_for_selector("text=Plano aprovado e visível", timeout=10000); pausa(pg,2000); ok("plano revisado e aprovado")
    pg.click("button[aria-label*='Sair'], button[title*='Sair']"); pg.wait_for_url("**/login")
    # 4. paciente vê o plano
    pg.goto(B+"/entrar"); pg.fill("input[type=email]",email); pg.fill("input[type=password]","Carla#Prado2026"); pg.click("button[type=submit]")
    pg.wait_for_url("**/paciente"); pausa(pg,1500)
    pg.wait_for_selector("text=Seu plano alimentar está pronto", timeout=8000); pausa(pg,2000)
    pg.click("text=Ver meu plano alimentar"); pg.wait_for_selector("text=Revisado e aprovado"); pg.wait_for_selector("text=Tapioca com coco"); pausa(pg,2500); ok("paciente vê o plano aprovado, com o alimento digitado pela nutricionista")
    pg.click("nav >> text=Meu nutricionista"); pg.wait_for_selector("text=Ana Carolina Silva"); pausa(pg,1500)
    pg.click("nav >> text=Meu perfil"); pg.wait_for_selector("text=Comando por voz"); pausa(pg,1500); ok("navegação pelo menu do paciente")
    pg.click("button[aria-label*='Sair'], button[title*='Sair']"); pg.wait_for_url("**/entrar"); pausa(pg,800)
    ctx.close(); b.close()
print("\n%d etapas OK" % len(passos)); print("erros de console:", erros or "nenhum")
raise SystemExit(0 if len(passos) == 12 else 1)
