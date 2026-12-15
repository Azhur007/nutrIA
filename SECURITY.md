# Segurança

🇧🇷 **Português** | 🇺🇸 [English](SECURITY.en.md)

## Reportar uma vulnerabilidade

Não abra uma issue pública. Use a aba **Security → Report a vulnerability** do repositório (GitHub Private Vulnerability Reporting) ou envie um e-mail ao mantenedor. Informe passos para reproduzir e o impacto.

## O que o projeto já faz

| Área | Controle |
|---|---|
| Autenticação | Senhas com BCrypt (custo 12); comparação com hash fictício para não revelar se o e-mail existe; mensagem genérica "E-mail ou senha inválidos." |
| Sessão | Cookie `NUTRIA_SESSION` HttpOnly, SameSite=Strict, `Secure` em produção; troca do ID de sessão no login; máximo de 5 sessões simultâneas |
| CSRF | Token duplo (`XSRF-TOKEN` + `X-XSRF-TOKEN`) em todo método de escrita |
| Força bruta | Limite por e-mail e por IP no login (5/20 em 15 min), na recuperação de senha (silencioso, sem revelar o limite) e na troca de senha. O front-end descarta `X-Forwarded-For`/`X-Real-IP` vindos do cliente, então o IP não pode ser forjado para burlar o limite |
| Autorização | Perfis separados (`/api/profissional/**`, `/api/paciente/**`), `anyRequest().denyAll()`; todo acesso do profissional a um paciente passa por verificação de vínculo (anti-IDOR, resposta 404) |
| Primeiro acesso / recuperação | Token UUID de uso único, validade de até 2 dias, consumido de forma atômica |
| Dados | SQL somente parametrizado; escape de `LIKE`; CPF validado (dígitos verificadores) e mascarado na tela do profissional; exclusão sempre lógica |
| Banco | Dois usuários: `nutria_migrator` (dono do schema, roda o Flyway) e `nutria_app` (apenas SELECT/INSERT/UPDATE e EXECUTE; sem DELETE nem DDL) |
| Upload de fotos | Verificação por assinatura (JPEG/PNG), limite de dimensões, redução na decodificação (anti decompression bomb), reencode para JPEG (remove EXIF), nome UUID, caminho confinado à pasta de armazenamento; fotos só saem por endpoint autenticado com `no-store` |
| Front-end | CSP com nonce por requisição e `strict-dynamic`, `X-Frame-Options: DENY`, `Referrer-Policy: no-referrer`, HSTS, Permissions-Policy; sem `dangerouslySetInnerHTML` (regra de lint como erro); validação de caminho em todas as chamadas à API |
| Serviço de IA | Chave interna comparada em tempo constante, corpo limitado a 4 KB, campos extras proibidos, documentação automática desativada, sem exposição de porta ao host |
| Contêineres | Usuário não-root, `cap_drop: ALL`, `no-new-privileges`, sistema de arquivos somente leitura onde possível; porta do banco só em `127.0.0.1` |
| Erros | Sem stack trace nem detalhes internos nas respostas |
| Disponibilidade | Corpo limitado a 32 MB também no proxy do Next.js (mesmo limite da API) e timeout de conexão de 15 s no Tomcat, para que uploads grandes não prendam conexões |

## Antes de colocar em produção

1. Deixe `SPRING_PROFILES_ACTIVE` vazio: o perfil `dev` carrega dados de demonstração (senha pública `Nutria@2026`) e escreve links de e-mail no log.
2. Use HTTPS e `COOKIE_SECURE=true`.
3. Gere senhas e `IA_CHAVE` aleatórias (`openssl rand -base64 32`). Nunca versione o `.env`.
4. Configure o SMTP real (`MAIL_*`).
5. Atrás de um proxy reverso (nginx etc.) que reescreve `X-Forwarded-For` com o IP real, defina `CONFIAR_PROXY_REVERSO=true`. Sem ele, todo acesso chega com o IP do proxy e o limite por IP passa a valer para todos juntos.
6. O limitador de tentativas é em memória, por instância. Com mais de uma instância da API, mova-o para Redis ou para o banco.
7. Coloque um proxy reverso com TLS e limite de tamanho de requisição na frente do front-end.
8. Faça backup criptografado do volume do banco e da pasta de fotos (dados de saúde: LGPD, art. 11).
9. Revise a retenção e a exclusão de dados conforme o termo de consentimento.

## Itens conhecidos / a fazer

- O bloqueio por e-mail após 5 tentativas erradas também pode ser usado para travar a conta de outra pessoa por 15 minutos. É a troca usual contra força bruta; um CAPTCHA após 3 erros reduziria esse efeito.
- Autenticação em dois fatores para o profissional.
- Trilha de auditoria (quem acessou qual paciente).
- Restrições adicionais no banco (por exemplo `CHECK` nas medidas) não foram aplicadas porque o esquema oficial não pode ser alterado sem aprovação.
