# nutria. — Sistema Virtual Inteligente de Orientação Nutricional

🇧🇷 **Português** | 🇺🇸 [English](README.en.md)

Projeto acadêmico desenvolvido **em grupo** por alunos do curso de **Engenharia de Software da Universidade de Mogi das Cruzes (UMC)**. Veja a equipe em [Autoria](#autoria).

A nutricionista cadastra o paciente, monta e aprova o plano alimentar e acompanha a evolução mensal (fotos e medidas). O paciente consulta o plano, envia os registros e vê a própria evolução, com indicadores corporais calculados automaticamente (IMC e relação cintura/altura).

<p align="center">
  <img src="docs/demonstracao.gif" alt="Demonstração do nutria: visão geral, aprovação do plano dentro da meta e primeiros passos do paciente" width="432">
</p>

> **Estado:** versão semi-completa, feita para estudo e continuidade. Não use com dados reais de pacientes antes de ler o [SECURITY.md](SECURITY.md).

## Ver o protótipo funcionando

**Só quer olhar?** Veja as [telas](#telas) abaixo ou baixe o vídeo [`docs/demonstracao.mp4`](docs/demonstracao.mp4) (1 minuto, com a jornada completa).

**Quer usar no seu computador:**

1. Instale o [Docker Desktop](https://www.docker.com/products/docker-desktop/) (gratuito) e abra-o.
2. **Windows:** dê duplo clique em `INICIAR-NUTRIA.bat`. **macOS/Linux:** rode `./iniciar.sh`.
3. Na primeira vez leva de 5 a 15 minutos (baixa e monta tudo). Depois o navegador abre sozinho em http://localhost:3000.
4. Para desligar: `PARAR-NUTRIA.bat` (ou `docker compose stop`).

O iniciador cria um `.env` com senhas aleatórias e liga o modo de demonstração (dados fictícios e usuários abaixo). Os quatro serviços (banco, serviço de cálculo, API e telas) sobem já conectados entre si.

## Telas

### Área da nutricionista

| Login | Visão geral |
|---|---|
| ![Login da nutricionista](docs/telas/login-profissional.jpg) | ![Visão geral do consultório](docs/telas/visao-geral.jpg) |
| **Cadastro de paciente** | **Plano acima da meta (aprovação bloqueada)** |
| ![Cadastro de paciente](docs/telas/cadastro-paciente.jpg) | ![Plano alimentar acima da meta](docs/telas/plano-acima-da-meta.jpg) |

### Área do paciente

| Login | Minha home |
|---|---|
| ![Login do paciente](docs/telas/login-paciente.jpg) | ![Home do paciente](docs/telas/home-paciente.jpg) |
| **Plano alimentar** | **Minha evolução** |
| ![Plano alimentar do paciente](docs/telas/plano-paciente.jpg) | ![Evolução do paciente](docs/telas/evolucao-paciente.jpg) |

### No celular

![Telas do paciente no celular](docs/telas/celular.jpg)

Todas as telas usam dados fictícios do modo demonstração.

## Arquitetura

```
navegador ──► frontend (Next.js 16 + React 19 + TypeScript) ──/api──► backend (Java 21 + Spring Boot 4) ──► PostgreSQL 16
                                                                          │
                                                                          └──► ia-service (Python + FastAPI)
```

| Pasta | Conteúdo |
|---|---|
| `frontend/` | Telas do protótipo do Figma: área do profissional e área do paciente |
| `backend/` | API REST, regras de negócio, segurança e migrações do banco (Flyway) |
| `backend/src/main/resources/db/migration` | Script oficial do banco, sem alterações: V1 tabelas, V2 procedures, V3 views, V4 índices |
| `backend/src/main/resources/db/dev` | Dados de demonstração, carregados só no perfil `dev` |
| `ia-service/` | Serviço de cálculo dos indicadores corporais (IMC e relação cintura/altura, por fórmulas fixas, sem IA) |
| `infra/postgres/` | Criação dos usuários do banco com privilégio mínimo |
| `scripts/auditoria/` | Auditorias automáticas: SQL dos repositórios e testes de segurança caixa-preta |

## Como rodar

### Com Docker (recomendado)

```bash
cp .env.example .env        # troque todas as senhas (ou use o INICIAR-NUTRIA.bat / iniciar.sh, que já gera senhas aleatórias)
docker compose up --build
```

Abra http://localhost:3000.

### Sem Docker (desenvolvimento)

Requisitos: Java 21, Maven 3.9, Node 22, Python 3.12+ e PostgreSQL 16.

1. **Banco**: crie o banco `nutria` e rode `infra/postgres/01-roles.sh` com as variáveis `POSTGRES_USER`, `POSTGRES_DB`, `NUTRIA_MIGRATOR_PASSWORD` e `NUTRIA_APP_PASSWORD`.
2. **Serviço de cálculo (ia-service)**:
   ```bash
   cd ia-service && pip install -r requirements.txt
   IA_CHAVE=<chave de 32+ caracteres> uvicorn app.main:app --port 8000
   ```
3. **API**:
   ```bash
   cd backend
   DB_URL=jdbc:postgresql://localhost:5432/nutria DB_APP_PASSWORD=... DB_MIGRATOR_PASSWORD=... \
   IA_CHAVE=<a mesma chave> SPRING_PROFILES_ACTIVE=dev mvn spring-boot:run
   ```
4. **Front-end**:
   ```bash
   cd frontend && npm ci
   BACKEND_URL=http://localhost:8080 NEXT_PUBLIC_MODO_DEMO=true npm run dev
   ```

### Usuários de demonstração (somente perfil `dev`)

São contas **fictícias**, criadas automaticamente quando o sistema roda no modo demonstração (o padrão do `INICIAR-NUTRIA.bat`). Elas só existem no computador de quem está rodando o projeto.

| Perfil | Login (e-mail) | Senha | Entrar em |
|---|---|---|---|
| Nutricionista | ana.silva@nutria.com.br | Nutria@2026 | `localhost:3000/login` |
| Nutricionista | ricardo.mendes@nutria.com.br | Nutria@2026 | `localhost:3000/login` |
| Paciente | mariana@email.com | Nutria@2026 | `localhost:3000/entrar` |
| Paciente (plano acima da meta, para testar a reprovação) | lucas.pereira@email.com | Nutria@2026 | `localhost:3000/entrar` |
| Paciente | beatriz.santos@email.com | Nutria@2026 | `localhost:3000/entrar` |
| Paciente | joao.ferreira@email.com | Nutria@2026 | `localhost:3000/entrar` |
| Paciente | camila.rocha@email.com | Nutria@2026 | `localhost:3000/entrar` |
| Paciente | rafael.lima@email.com | Nutria@2026 | `localhost:3000/entrar` |
| Paciente | juliana.costa@email.com | Nutria@2026 | `localhost:3000/entrar` |
| Paciente | pedro.almeida@email.com | Nutria@2026 | `localhost:3000/entrar` |
| Paciente (da nutricionista Ricardo) | fernanda.souza@email.com | Nutria@2026 | `localhost:3000/entrar` |

Após 5 senhas erradas no mesmo e-mail, a conta fica bloqueada por 15 minutos (proteção contra força bruta).

No perfil `dev` os e-mails (primeiro acesso, recuperação de senha) não são enviados: o link aparece no log da API.

## Funcionalidades

**Profissional:** login, recuperar senha, visão geral, meus pacientes (com cadastro), avaliação do paciente (medidas, fotos, indicadores corporais, editor e aprovação do plano, consultas), acompanhamento e gerenciamento da equipe.

**Paciente:** entrar, definir senha com termo de consentimento (LGPD), primeiros passos, minha home, plano alimentar, fotos e medidas, minha evolução, meu nutricionista e meu perfil (com comando por voz).

## Testes e auditorias

```bash
# API: unitários + integração contra PostgreSQL real (precisa do banco com os papéis criados)
cd backend && mvn verify

# Front-end
cd frontend && npm run lint && npm run typecheck && npm test && npm run build

# Serviço de cálculo (ia-service)
cd ia-service && pip install -r requirements-dev.txt && pytest

# Auditoria de todos os comandos SQL da API como usuário nutria_app
python3 scripts/auditoria/testar_sql_repositorios.py backend/src/main/java "host=localhost dbname=nutria user=nutria_app"

# Auditoria de segurança caixa-preta com a aplicação rodando (perfil dev), 98 verificações
pip install -r scripts/auditoria/requirements.txt
python scripts/auditoria/auditoria_caixa_preta.py --web http://localhost:3000 --api http://localhost:8080

# Jornada completa no navegador (12 etapas) e acessibilidade WCAG 2 AA + layout no celular
python scripts/auditoria/jornada_navegador.py --web http://localhost:3000 --log-api api.log
python scripts/auditoria/acessibilidade.py --web http://localhost:3000 --axe node_modules/axe-core/axe.min.js
```

O GitHub Actions (`.github/workflows/ci.yml`) roda a cada push os testes da API, do front-end e do serviço de cálculo, além de `npm audit`, `pip-audit`, `bandit` e a busca de segredos com gitleaks.

## Segurança

Veja o [SECURITY.md](SECURITY.md): controles implementados, checklist para produção e como reportar vulnerabilidades.

## Autoria

Projeto desenvolvido em grupo na **Universidade de Mogi das Cruzes (UMC)**, curso de **Engenharia de Software**, nas disciplinas de Engenharia de Software (prof.ª Vanessa Gomes Albuquerque) e Banco de Dados (prof. Terigi Augusto Scardovelli).

| Integrante | Papel no grupo |
|---|---|
| Raphael Pedro Oliveira Moraes e Silva | Product Owner |
| Giovanna Tolentino da Mota | Scrum Master |
| Arthur da Silva Pinheiro | Desenvolvedor / pentester |
| João Paulo Médici | Desenvolvedor back-end |
| Gabriel Alves Barbosa | Desenvolvedor back-end |
| Kallil Alves Menezes | Desenvolvedor front-end |
| Carla Stefani Pires Azeredo | Desenvolvedora front-end |
| Giovanna Camera Gracetti | Desenvolvedora de banco de dados |
