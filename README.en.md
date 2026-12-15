# nutria. — Intelligent Virtual Nutritional Guidance System

🇧🇷 [Português](README.md) | 🇺🇸 **English**

Academic project developed **as a team** by **Software Engineering** students at the **University of Mogi das Cruzes (UMC)**, Brazil. See the team under [Authors](#authors).

The nutritionist registers the patient, builds and approves the meal plan and follows the monthly progress (photos and measurements). The patient views the plan, sends their records and sees their own progress, with body indicators calculated automatically (BMI and waist-to-height ratio).

<p align="center">
  <img src="docs/demonstration-en.gif" alt="nutria demo: overview, approval of a meal plan within the goal and the patient's first steps" width="432">
</p>

> **Status:** semi-complete version, built for study and further development. Do not use it with real patient data before reading [SECURITY.en.md](SECURITY.en.md).
>
> **Note:** the application interface and the demo data are in Brazilian Portuguese.

## See the prototype running

**Just want to look?** See the [screens](#screens) below or download the video [`docs/demonstration-en.mp4`](docs/demonstration-en.mp4) (1 minute, with the full journey, captions in English).

**Want to run it on your computer:**

1. Install [Docker Desktop](https://www.docker.com/products/docker-desktop/) (free) and open it.
2. **Windows:** double-click `INICIAR-NUTRIA.bat`. **macOS/Linux:** run `./iniciar.sh`.
3. The first time takes 5 to 15 minutes (it downloads and builds everything). After that the browser opens by itself at http://localhost:3000.
4. To shut it down: `PARAR-NUTRIA.bat` (or `docker compose stop`).

The launcher creates a `.env` with random passwords and turns on demo mode (fictitious data and the users below). The four services (database, calculation service, API and screens) start already connected to each other.

## Screens

### Nutritionist area

| Login | Overview |
|---|---|
| ![Nutritionist login](docs/telas/login-profissional.jpg) | ![Practice overview](docs/telas/visao-geral.jpg) |
| **Patient registration** | **Plan above the goal (approval blocked)** |
| ![Patient registration](docs/telas/cadastro-paciente.jpg) | ![Meal plan above the goal](docs/telas/plano-acima-da-meta.jpg) |

### Patient area

| Login | My home |
|---|---|
| ![Patient login](docs/telas/login-paciente.jpg) | ![Patient home](docs/telas/home-paciente.jpg) |
| **Meal plan** | **My progress** |
| ![Patient meal plan](docs/telas/plano-paciente.jpg) | ![Patient progress](docs/telas/evolucao-paciente.jpg) |

### On mobile

![Patient screens on mobile](docs/telas/celular.jpg)

All screens use fictitious data from demo mode.

## Architecture

```
browser ──► frontend (Next.js 16 + React 19 + TypeScript) ──/api──► backend (Java 21 + Spring Boot 4) ──► PostgreSQL 16
                                                                       │
                                                                       └──► ia-service (Python + FastAPI)
```

| Folder | Contents |
|---|---|
| `frontend/` | Screens from the Figma prototype: professional area and patient area |
| `backend/` | REST API, business rules, security and database migrations (Flyway) |
| `backend/src/main/resources/db/migration` | Official database script, unchanged: V1 tables, V2 procedures, V3 views, V4 indexes |
| `backend/src/main/resources/db/dev` | Demo data, loaded only with the `dev` profile |
| `ia-service/` | Body indicator calculation service (BMI and waist-to-height ratio, using fixed formulas, no AI) |
| `infra/postgres/` | Creation of the database users with least privilege |
| `scripts/auditoria/` | Automated audits: SQL of the repositories and black-box security tests |

## How to run

### With Docker (recommended)

```bash
cp .env.example .env        # change all passwords (or use INICIAR-NUTRIA.bat / iniciar.sh, which already generate random passwords)
docker compose up --build
```

Open http://localhost:3000.

### Without Docker (development)

Requirements: Java 21, Maven 3.9, Node 22, Python 3.12+ and PostgreSQL 16.

1. **Database**: create the `nutria` database and run `infra/postgres/01-roles.sh` with the variables `POSTGRES_USER`, `POSTGRES_DB`, `NUTRIA_MIGRATOR_PASSWORD` and `NUTRIA_APP_PASSWORD`.
2. **Calculation service (ia-service)**:
   ```bash
   cd ia-service && pip install -r requirements.txt
   IA_CHAVE=<key with 32+ characters> uvicorn app.main:app --port 8000
   ```
3. **API**:
   ```bash
   cd backend
   DB_URL=jdbc:postgresql://localhost:5432/nutria DB_APP_PASSWORD=... DB_MIGRATOR_PASSWORD=... \
   IA_CHAVE=<the same key> SPRING_PROFILES_ACTIVE=dev mvn spring-boot:run
   ```
4. **Front-end**:
   ```bash
   cd frontend && npm ci
   BACKEND_URL=http://localhost:8080 NEXT_PUBLIC_MODO_DEMO=true npm run dev
   ```

### Demo users (`dev` profile only)

These are **fictitious** accounts, created automatically when the system runs in demo mode (the default of `INICIAR-NUTRIA.bat`). They only exist on the computer of whoever is running the project.

| Profile | Login (e-mail) | Password | Sign in at |
|---|---|---|---|
| Nutritionist | ana.silva@nutria.com.br | Nutria@2026 | `localhost:3000/login` |
| Nutritionist | ricardo.mendes@nutria.com.br | Nutria@2026 | `localhost:3000/login` |
| Patient | mariana@email.com | Nutria@2026 | `localhost:3000/entrar` |
| Patient (plan above the goal, to test the rejection) | lucas.pereira@email.com | Nutria@2026 | `localhost:3000/entrar` |
| Patient | beatriz.santos@email.com | Nutria@2026 | `localhost:3000/entrar` |
| Patient | joao.ferreira@email.com | Nutria@2026 | `localhost:3000/entrar` |
| Patient | camila.rocha@email.com | Nutria@2026 | `localhost:3000/entrar` |
| Patient | rafael.lima@email.com | Nutria@2026 | `localhost:3000/entrar` |
| Patient | juliana.costa@email.com | Nutria@2026 | `localhost:3000/entrar` |
| Patient | pedro.almeida@email.com | Nutria@2026 | `localhost:3000/entrar` |
| Patient (of nutritionist Ricardo) | fernanda.souza@email.com | Nutria@2026 | `localhost:3000/entrar` |

After 5 wrong passwords for the same e-mail, the account is locked for 15 minutes (brute-force protection).

With the `dev` profile, e-mails (first access, password recovery) are not sent: the link appears in the API log.

## Features

**Professional:** login, password recovery, overview, my patients (with registration), patient assessment (measurements, photos, body indicators, meal plan editor and approval, appointments), follow-up and team management.

**Patient:** sign in, set password with consent form (LGPD, Brazil's data protection law), first steps, my home, meal plan, photos and measurements, my progress, my nutritionist and my profile (with voice command).

## Tests and audits

```bash
# API: unit + integration tests against a real PostgreSQL (needs the database with the roles created)
cd backend && mvn verify

# Front-end
cd frontend && npm run lint && npm run typecheck && npm test && npm run build

# Calculation service (ia-service)
cd ia-service && pip install -r requirements-dev.txt && pytest

# Audit of every SQL command of the API as the nutria_app user
python3 scripts/auditoria/testar_sql_repositorios.py backend/src/main/java "host=localhost dbname=nutria user=nutria_app"

# Black-box security audit with the application running (dev profile), 98 checks
pip install -r scripts/auditoria/requirements.txt
python scripts/auditoria/auditoria_caixa_preta.py --web http://localhost:3000 --api http://localhost:8080

# Full browser journey (12 steps) and WCAG 2 AA accessibility + mobile layout
python scripts/auditoria/jornada_navegador.py --web http://localhost:3000 --log-api api.log
python scripts/auditoria/acessibilidade.py --web http://localhost:3000 --axe node_modules/axe-core/axe.min.js
```

GitHub Actions (`.github/workflows/ci.yml`) runs, on every push, the API, front-end and calculation service tests, plus `npm audit`, `pip-audit`, `bandit` and secret scanning with gitleaks.

## Security

See [SECURITY.en.md](SECURITY.en.md): implemented controls, production checklist and how to report vulnerabilities.

## Authors

Project developed as a team at the **University of Mogi das Cruzes (UMC)**, **Software Engineering** program, in the Software Engineering (Prof. Vanessa Gomes Albuquerque) and Databases (Prof. Terigi Augusto Scardovelli) courses.

| Member | Role in the team |
|---|---|
| Raphael Pedro Oliveira Moraes e Silva | Product Owner |
| Giovanna Tolentino da Mota | Scrum Master |
| Arthur da Silva Pinheiro | Developer / pentester |
| João Paulo Médici | Back-end developer |
| Gabriel Alves Barbosa | Back-end developer |
| Kallil Alves Menezes | Front-end developer |
| Carla Stefani Pires Azeredo | Front-end developer |
| Giovanna Camera Gracetti | Database developer |
