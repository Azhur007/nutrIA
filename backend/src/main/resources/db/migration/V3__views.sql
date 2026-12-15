-- Migração gerada a partir do script oficial banco_documentação (sem alterações no conteúdo).

--VIEWS

-- VIEW 1: QUANTIDADE DE PACIENTES POR NUTRICIONISTA
-- Justificativa: mostra quantos pacientes ativos cada nutricionista atende, permitindo à gestão da clínica distribuir melhor os pacientes e identificar profissionais sobrecarregados ou com agenda livre.
create or replace view v_pacientes_por_nutricionista as
select upr.nome as nutricionista, pr.crn_numero, pr.crn_regional, count(up.id) as qtd_pacientes_ativos
from profissional as pr
inner join usuario as upr on upr.id = pr.fk_usuario_id
left join paciente as p on p.id_profissional = pr.fk_usuario_id
left join usuario as up on up.id = p.fk_usuario_id and up.status_ativo_ou_nao = true
where upr.status_ativo_ou_nao = true
group by upr.nome, pr.crn_numero, pr.crn_regional
order by qtd_pacientes_ativos desc;


-- VIEW 2: CONSULTAS REALIZADAS POR NUTRICIONISTA EM CADA MÊS
-- Justificativa: resume a produtividade mensal de cada nutricionista pela quantidade de consultas, apoiando o acompanhamento de desempenho e o planejamento da agenda da clínica.
create or replace view v_consultas_por_mes as
select upr.nome as nutricionista, to_char(c.data_hora, 'MM/YYYY') as mes, count(c.id) as qtd_consultas
from consulta as c
inner join usuario as upr on upr.id = c.id_profissional
where c.status_ativo_ou_nao = true
group by upr.nome, to_char(c.data_hora, 'MM/YYYY')
order by mes, upr.nome;


-- VIEW 3: SITUAÇÃO DOS PLANOS ALIMENTARES POR NUTRICIONISTA
-- Justificativa: mostra, para cada nutricionista, quantos planos ativos já foram aprovados e quantos ainda estão pendentes, ajudando a gestão a cobrar a análise dos planos em atraso.
create or replace view v_situacao_planos as
select upr.nome as nutricionista,
       count(case when pa.aprovacao = true then 1 end) as planos_aprovados,
       count(case when pa.aprovacao = false then 1 end) as planos_pendentes
from plano_alimentar as pa
inner join paciente as p on p.fk_usuario_id = pa.id_paciente
inner join usuario as upr on upr.id = p.id_profissional
where pa.status_ativo_ou_nao = true
group by upr.nome
order by planos_pendentes desc;


-- VIEW 4: CALORIAS CADASTRADAS NO PLANO EM RELAÇÃO À META
-- Justificativa: compara a soma das calorias dos alimentos de cada plano com a meta de calorias diárias e mostra o percentual atingido, permitindo identificar planos montados acima ou abaixo do objetivo.
create or replace view v_calorias_x_meta as
select u.nome as paciente, pa.caloria_diaria as meta, sum(ra.caloria_porcao) as calorias_cadastradas,
       round(sum(ra.caloria_porcao) * 100 / pa.caloria_diaria, 2) as percentual_da_meta
from plano_alimentar as pa
inner join usuario as u on u.id = pa.id_paciente
inner join refeicao as r on r.id_plano_alimentar = pa.id and r.status_ativo_ou_nao = true
inner join registro_alimento as ra on ra.id_refeicao = r.id and ra.status_ativo_ou_nao = true
where pa.status_ativo_ou_nao = true
group by pa.id, u.nome, pa.caloria_diaria
order by percentual_da_meta;


-- VIEW 5: EVOLUÇÃO DE PESO DOS PACIENTES
-- Justificativa: compara o peso da primeira e da última estimativa de composição corporal de cada paciente, mostrando quanto ele ganhou ou perdeu e servindo de indicador de resultado do acompanhamento nutricional.
create or replace view v_evolucao_peso as
select u.nome as paciente, count(e.id) as qtd_estimativas,
       (select e1.peso from estimativa_comp_corporal as e1 where e1.id_paciente = u.id and e1.status_ativo_ou_nao = true order by e1.dataa asc limit 1) as peso_inicial,
       (select e2.peso from estimativa_comp_corporal as e2 where e2.id_paciente = u.id and e2.status_ativo_ou_nao = true order by e2.dataa desc limit 1) as peso_atual,
       (select e2.peso from estimativa_comp_corporal as e2 where e2.id_paciente = u.id and e2.status_ativo_ou_nao = true order by e2.dataa desc limit 1)
     - (select e1.peso from estimativa_comp_corporal as e1 where e1.id_paciente = u.id and e1.status_ativo_ou_nao = true order by e1.dataa asc limit 1) as variacao_peso
from estimativa_comp_corporal as e
inner join usuario as u on u.id = e.id_paciente
where e.status_ativo_ou_nao = true
group by u.id, u.nome
order by u.nome;


-- VIEW 6: ALIMENTOS MAIS UTILIZADOS NOS PLANOS
-- Justificativa: classifica os alimentos pela quantidade de refeições em que aparecem e pelas calorias que somam, ajudando a definir quais alimentos priorizar no cadastro e a conhecer o perfil dos cardápios montados.
create or replace view v_alimentos_mais_usados as
select a.nome as alimento, count(ra.id_refeicao) as qtd_refeicoes, sum(ra.caloria_porcao) as total_calorias
from alimento as a
inner join registro_alimento as ra on ra.id_alimento = a.id and ra.status_ativo_ou_nao = true
where a.status_ativo_ou_nao = true
group by a.nome
order by qtd_refeicoes desc, total_calorias desc;


-- VIEW 7: USUÁRIOS POR PERFIL, SITUAÇÃO E USO DE COMANDO DE VOZ
-- Justificativa: mostra quantos usuários existem em cada perfil, quantos estão ativos ou inativos e quantos usam comando de voz, apoiando decisões sobre crescimento da base e sobre os recursos de acessibilidade.
create or replace view v_usuarios_por_perfil as
select perfil,
       count(*) as total_usuarios,
       count(case when status_ativo_ou_nao = true then 1 end) as ativos,
       count(case when status_ativo_ou_nao = false then 1 end) as inativos,
       count(case when comando_voz = true then 1 end) as usam_comando_voz
from usuario
group by perfil
order by perfil;


-- VIEW 8: PAINEL GERAL DO SISTEMA
-- Justificativa: reúne em uma única linha os principais números do sistema (profissionais, pacientes, planos, consultas e estimativas ativos), servindo de resumo rápido para a gestão acompanhar o uso da plataforma.
create or replace view v_painel_geral as
select
    (select count(*) from profissional as pr inner join usuario as u on u.id = pr.fk_usuario_id where u.status_ativo_ou_nao = true) as profissionais_ativos,
    (select count(*) from paciente as p inner join usuario as u on u.id = p.fk_usuario_id where u.status_ativo_ou_nao = true) as pacientes_ativos,
    (select count(*) from plano_alimentar where status_ativo_ou_nao = true and aprovacao = true) as planos_aprovados,
    (select count(*) from plano_alimentar where status_ativo_ou_nao = true and aprovacao = false) as planos_pendentes,
    (select count(*) from consulta where status_ativo_ou_nao = true) as consultas_ativas,
    (select count(*) from estimativa_comp_corporal where status_ativo_ou_nao = true) as estimativas_ativas;
