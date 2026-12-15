-- Migração gerada a partir do script oficial banco_documentação (sem alterações no conteúdo).

--INDICES PARA AGILIZAR CONSULTAS

-- ÍNDICE 1: PACIENTES POR NUTRICIONISTA
-- Justificativa: a coluna id_profissional da tabela paciente é usada com frequência para ligar o paciente ao seu nutricionista (consulta 1 e views 1 e 3). Sem índice, o banco precisa ler a tabela paciente inteira para achar os pacientes de um profissional; com o índice, a busca vai direto aos pacientes daquele nutricionista.
create index idx_paciente_id_profissional on paciente (id_profissional);

-- ÍNDICE 2: AGENDA DE CONSULTAS DO NUTRICIONISTA
-- Justificativa: as consultas são buscadas com frequência pelo nutricionista e pela data e hora, para montar a agenda e o relatório mensal (consulta 4 e view 2). O índice composto por id_profissional e data_hora encontra as consultas de um profissional já ordenadas por data, agilizando a agenda e os filtros por período.
create index idx_consulta_profissional_data on consulta (id_profissional, data_hora);

-- ÍNDICE 3: REFEIÇÕES DE CADA PLANO ALIMENTAR
-- Justificativa: a coluna id_plano_alimentar da tabela refeicao é usada sempre que o cardápio do paciente é montado ou as calorias do plano são somadas (consultas 2 e 3 e view 4). O índice permite encontrar rapidamente as refeições de um plano, sem percorrer todas as refeições cadastradas.
create index idx_refeicao_id_plano_alimentar on refeicao (id_plano_alimentar);
