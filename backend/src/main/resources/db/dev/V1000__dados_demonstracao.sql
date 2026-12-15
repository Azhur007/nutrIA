-- DADOS DE DEMONSTRAÇÃO (somente perfil "dev").
-- Senha de todas as contas: Nutria@2026 (hash bcrypt). Nunca carregue este arquivo em produção.

insert into usuario (comando_voz, nome, email, senha, telefone, perfil) values
(false, 'Ana Carolina Silva', 'ana.silva@nutria.com.br', '$2a$12$jJaFkXHYaoA1IUSvXAkQjO8TcGtF5u2PKQEJwExDbOGlgPryayeDS', '11987654321', 'profissional'),
(false, 'Ricardo Mendes', 'ricardo.mendes@nutria.com.br', '$2a$12$jJaFkXHYaoA1IUSvXAkQjO8TcGtF5u2PKQEJwExDbOGlgPryayeDS', '11976543210', 'profissional'),
(true,  'Mariana Oliveira', 'mariana@email.com', '$2a$12$jJaFkXHYaoA1IUSvXAkQjO8TcGtF5u2PKQEJwExDbOGlgPryayeDS', '11991234567', 'paciente'),
(false, 'Lucas Pereira', 'lucas.pereira@email.com', '$2a$12$jJaFkXHYaoA1IUSvXAkQjO8TcGtF5u2PKQEJwExDbOGlgPryayeDS', '11992345678', 'paciente'),
(false, 'Beatriz Santos', 'beatriz.santos@email.com', '$2a$12$jJaFkXHYaoA1IUSvXAkQjO8TcGtF5u2PKQEJwExDbOGlgPryayeDS', '11993456789', 'paciente'),
(false, 'João Ferreira', 'joao.ferreira@email.com', '$2a$12$jJaFkXHYaoA1IUSvXAkQjO8TcGtF5u2PKQEJwExDbOGlgPryayeDS', '11994567890', 'paciente'),
(false, 'Camila Rocha', 'camila.rocha@email.com', '$2a$12$jJaFkXHYaoA1IUSvXAkQjO8TcGtF5u2PKQEJwExDbOGlgPryayeDS', '11995678901', 'paciente'),
(false, 'Rafael Lima', 'rafael.lima@email.com', '$2a$12$jJaFkXHYaoA1IUSvXAkQjO8TcGtF5u2PKQEJwExDbOGlgPryayeDS', '11996789012', 'paciente'),
(false, 'Juliana Costa', 'juliana.costa@email.com', '$2a$12$jJaFkXHYaoA1IUSvXAkQjO8TcGtF5u2PKQEJwExDbOGlgPryayeDS', '11997890123', 'paciente'),
(false, 'Pedro Almeida', 'pedro.almeida@email.com', '$2a$12$jJaFkXHYaoA1IUSvXAkQjO8TcGtF5u2PKQEJwExDbOGlgPryayeDS', '11998901234', 'paciente'),
(false, 'Fernanda Souza', 'fernanda.souza@email.com', '$2a$12$jJaFkXHYaoA1IUSvXAkQjO8TcGtF5u2PKQEJwExDbOGlgPryayeDS', '11999012345', 'paciente');

insert into profissional (fk_usuario_id, crn_numero, crn_regional) values
((select id from usuario where email = 'ana.silva@nutria.com.br'), '45892', 'CRN-3'),
((select id from usuario where email = 'ricardo.mendes@nutria.com.br'), '52108', 'CRN-3');

insert into paciente (fk_usuario_id, id_profissional, data_consentimento, cpf, data_nasc, altura, peso, objetivo, rotina, restricao_alimentar)
select u.id, pr.fk_usuario_id, d.consentimento, d.cpf, d.nasc, d.altura, d.peso, d.objetivo, d.rotina, d.restricao
from (values
    ('mariana@email.com',        'ana.silva@nutria.com.br',      current_date - 365, '52601815906', date '1994-03-12', 1.65, 72.40, 'Emagrecimento',   'Trabalho em escritório, caminhada 3x por semana', 'Intolerância à lactose'),
    ('lucas.pereira@email.com',  'ana.silva@nutria.com.br',      current_date - 40,  '08301661305', date '1990-07-25', 1.78, 84.10, 'Emagrecimento',   'Trabalho noturno', null),
    ('beatriz.santos@email.com', 'ana.silva@nutria.com.br',      current_date - 20,  '18609139034', date '1998-11-02', 1.60, 55.30, 'Ganho de massa',  'Musculação 4x por semana', 'Vegetariana'),
    ('joao.ferreira@email.com',  'ana.silva@nutria.com.br',      null,               '99603082430', date '1985-01-30', 1.82, 95.00, 'Emagrecimento',   null, null),
    ('camila.rocha@email.com',   'ana.silva@nutria.com.br',      current_date - 200, '62819482112', date '1992-05-18', 1.70, 63.80, 'Manutenção',      'Corrida aos fins de semana', null),
    ('rafael.lima@email.com',    'ana.silva@nutria.com.br',      null,               '99351819019', date '2000-09-09', 1.75, 70.00, 'Ganho de massa',  null, null),
    ('juliana.costa@email.com',  'ana.silva@nutria.com.br',      current_date - 150, '93786579741', date '1988-12-21', 1.62, 68.20, 'Emagrecimento',   'Home office', 'Glúten'),
    ('pedro.almeida@email.com',  'ana.silva@nutria.com.br',      current_date - 120, '54323194897', date '1979-04-04', 1.80, 88.50, 'Manutenção',      'Ciclismo diário', null),
    ('fernanda.souza@email.com', 'ricardo.mendes@nutria.com.br', current_date - 60,  '75749118606', date '1996-08-14', 1.68, 61.00, 'Manutenção',      null, null)
) as d(email, email_prof, consentimento, cpf, nasc, altura, peso, objetivo, rotina, restricao)
join usuario u on u.email = d.email
join usuario up on up.email = d.email_prof
join profissional pr on pr.fk_usuario_id = up.id;

insert into alimento (nome) values
('Pão integral'), ('Ovo mexido'), ('Mamão papaia'), ('Café sem açúcar'), ('Iogurte natural'), ('Granola'),
('Arroz integral'), ('Feijão carioca'), ('Peito de frango grelhado'), ('Salada de folhas'), ('Azeite de oliva'),
('Banana prata'), ('Pasta de amendoim'), ('Filé de tilápia'), ('Batata-doce cozida'), ('Legumes no vapor'),
('Aveia em flocos'), ('Maçã'), ('Queijo branco'), ('Tapioca'), ('Carne moída magra'), ('Brócolis'),
('Abacate'), ('Leite desnatado'), ('Castanha-do-pará'), ('Quinoa'), ('Lentilha'), ('Tofu'), ('Morango'), ('Cuscuz de milho');

-- Registros mensais (estimativas) — sempre terminando no mês anterior ao atual
insert into estimativa_comp_corporal (id_paciente, dataa, altura, peso, tronco, barriga, ante_braco, panturrilha, coxa, braco)
select u.id,
       (date_trunc('month', current_date) - make_interval(months => m) + interval '14 days')::date,
       1.65, round((72.40 + 0.55 * (m - 1))::numeric, 2), round((96 + 0.4 * (m - 1))::numeric, 2),
       round((84 + 0.6 * (m - 1))::numeric, 2), 25.00, 36.00, round((58 + 0.3 * (m - 1))::numeric, 2), 29.50
from usuario u, generate_series(1, 12) as m
where u.email = 'mariana@email.com';

insert into estimativa_comp_corporal (id_paciente, dataa, altura, peso, tronco, barriga, ante_braco, panturrilha, coxa, braco)
select u.id, (date_trunc('month', current_date) - make_interval(months => m) + interval '9 days')::date,
       d.altura, d.peso + 0.4 * (m - 1), d.tronco, d.barriga + 0.3 * (m - 1), d.ante, d.pant, d.coxa, d.braco
from (values
    ('lucas.pereira@email.com',  1.78, 84.10, 104.0, 96.0, 28.0, 39.0, 60.0, 33.0, 1),
    ('beatriz.santos@email.com', 1.60, 55.30,  86.0, 68.0, 23.0, 34.0, 52.0, 26.0, 1),
    ('camila.rocha@email.com',   1.70, 63.80,  90.0, 72.0, 24.0, 35.0, 55.0, 27.0, 6),
    ('juliana.costa@email.com',  1.62, 68.20,  94.0, 82.0, 25.0, 36.0, 57.0, 29.0, 5),
    ('pedro.almeida@email.com',  1.80, 88.50, 106.0, 94.0, 29.0, 40.0, 61.0, 34.0, 4),
    ('fernanda.souza@email.com', 1.68, 61.00,  88.0, 70.0, 23.0, 34.0, 53.0, 26.0, 2)
) as d(email, altura, peso, tronco, barriga, ante, pant, coxa, braco, meses)
join usuario u on u.email = d.email
cross join lateral generate_series(1, d.meses) as m;

-- Planos alimentares
insert into plano_alimentar (id_paciente, caloria_diaria, obs_profissional, aprovacao, data_aprovacao, data_criacao)
select u.id, d.meta, d.obs, d.aprovado, case when d.aprovado then current_date - 30 end, current_date - 45
from (values
    ('mariana@email.com',        1800.00, 'Priorizar proteínas magras e fibras. Hidratação de 2 L/dia.', true),
    ('lucas.pereira@email.com',  2000.00, 'Rever lanches do turno da noite.', false),
    ('camila.rocha@email.com',   2100.00, 'Manter rotina de treinos.', true),
    ('juliana.costa@email.com',  1800.00, 'Plano sem glúten.', true),
    ('pedro.almeida@email.com',  2400.00, 'Reforçar carboidratos antes do pedal.', true),
    ('fernanda.souza@email.com', 1900.00, null, true)
) as d(email, meta, obs, aprovado)
join usuario u on u.email = d.email;

-- Refeições e alimentos (mesmo cardápio-base para todos os planos de demonstração)
insert into refeicao (id_plano_alimentar, horario)
select pa.id, h.horario
from plano_alimentar pa
cross join (values (time '07:30'), (time '10:00'), (time '12:30'), (time '16:00'), (time '19:30')) as h(horario);

insert into registro_alimento (id_refeicao, id_alimento, caloria_porcao)
select r.id, a.id, i.kcal
from refeicao r
join plano_alimentar pa on pa.id = r.id_plano_alimentar
join usuario u on u.id = pa.id_paciente
join (values
    (time '07:30', 'Pão integral', 140.00), (time '07:30', 'Ovo mexido', 150.00), (time '07:30', 'Mamão papaia', 60.00), (time '07:30', 'Café sem açúcar', 5.00),
    (time '10:00', 'Iogurte natural', 100.00), (time '10:00', 'Granola', 90.00),
    (time '12:30', 'Arroz integral', 200.00), (time '12:30', 'Feijão carioca', 130.00), (time '12:30', 'Peito de frango grelhado', 230.00), (time '12:30', 'Salada de folhas', 30.00), (time '12:30', 'Azeite de oliva', 40.00),
    (time '16:00', 'Banana prata', 90.00), (time '16:00', 'Pasta de amendoim', 80.00),
    (time '19:30', 'Filé de tilápia', 200.00), (time '19:30', 'Batata-doce cozida', 120.00), (time '19:30', 'Legumes no vapor', 60.00)
) as i(horario, alimento, kcal) on i.horario = r.horario
join alimento a on a.nome = i.alimento;

-- Lucas: lanche extra que ultrapassa a meta, para demonstrar a regra da aprovação (transação)
insert into refeicao (id_plano_alimentar, horario)
select pa.id, time '23:00' from plano_alimentar pa join usuario u on u.id = pa.id_paciente where u.email = 'lucas.pereira@email.com';

insert into registro_alimento (id_refeicao, id_alimento, caloria_porcao)
select r.id, a.id, 400.00
from refeicao r
join plano_alimentar pa on pa.id = r.id_plano_alimentar
join usuario u on u.id = pa.id_paciente
join alimento a on a.nome = 'Tapioca'
where u.email = 'lucas.pereira@email.com' and r.horario = time '23:00';

-- Consultas
insert into consulta (id_paciente, id_profissional, data_hora, observacao)
select p.fk_usuario_id, p.id_profissional, d.quando, d.obs
from (values
    ('mariana@email.com',       localtimestamp(0) - interval '30 days', 'Plano alimentar aprovado'),
    ('mariana@email.com',       localtimestamp(0) - interval '90 days', 'Retorno: boa adesão ao plano'),
    ('camila.rocha@email.com',  localtimestamp(0) - interval '30 days', 'Plano alimentar aprovado'),
    ('juliana.costa@email.com', localtimestamp(0) - interval '30 days', 'Plano alimentar aprovado'),
    ('pedro.almeida@email.com', localtimestamp(0) - interval '30 days', 'Plano alimentar aprovado'),
    ('fernanda.souza@email.com',localtimestamp(0) - interval '30 days', 'Plano alimentar aprovado')
) as d(email, quando, obs)
join usuario u on u.email = d.email
join paciente p on p.fk_usuario_id = u.id;
