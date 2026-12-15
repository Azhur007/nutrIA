-- Migração gerada a partir do script oficial banco_documentação (sem alterações no conteúdo).

--FUNÇÕES

-- PROCEDURE DA TABELA USUARIO
-- INSERÇÃO NA TABELA USUARIO
create or replace procedure inserir_usuario(p_comando_voz bool, p_nome varchar(150), p_email varchar(254), p_senha varchar(255), p_telefone varchar(20), p_perfil varchar(150))
language plpgsql
as $$
begin
    insert into usuario (comando_voz, nome, email, senha, telefone, perfil, status_ativo_ou_nao)
    values (p_comando_voz, p_nome, p_email, p_senha, p_telefone, p_perfil, true);
end;
$$;

-- ATUALIZAÇÃO NA TABELA USUARIO
create or replace procedure atualizar_usuario(p_id int, p_comando_voz bool, p_nome varchar(150), p_email varchar(254), p_senha varchar(255), p_telefone varchar(20))
language plpgsql
as $$
begin
    update usuario
    set comando_voz = p_comando_voz, nome = p_nome, email = p_email, senha = p_senha, telefone = p_telefone
    where id = p_id;
end;
$$;

-- EXCLUSÃO LÓGICA NA TABELA USUARIO
create or replace procedure excluir_usuario(p_id int)
language plpgsql
as $$
begin
    update usuario set status_ativo_ou_nao = false where id = p_id;
end;
$$;

-- PROCEDURE DA TABELA ALIMENTO
-- INSERÇÃO NA TABELA ALIMENTO
create or replace procedure inserir_alimento(p_nome varchar(100))
language plpgsql
as $$
begin
    insert into alimento (nome) values (p_nome);
end;
$$;

-- ATUALIZAÇÃO NA TABELA ALIMENTO
create or replace procedure atualizar_alimento(p_id int, p_nome varchar(100))
language plpgsql
as $$
begin
    update alimento set nome = p_nome where id = p_id;
end;
$$;

-- EXCLUSÃO LÓGICA NA TABELA ALIMENTO
create or replace procedure excluir_alimento(p_id int)
language plpgsql
as $$
begin
    update alimento set status_ativo_ou_nao = false where id = p_id;
end;
$$;

-- PROCEDURE DA TABELA TOKENN
-- INSERÇÃO NA TABELA TOKENN
create or replace procedure inserir_tokenn(p_fk_usuario_id int)
language plpgsql
as $$
begin
    insert into tokenn (data, status_valido_ou_n, fk_usuario_id)
    values (current_date, true, p_fk_usuario_id);
end;
$$;

-- ATUALIZAÇÃO NA TABELA TOKENN
create or replace procedure atualizar_tokenn(p_codigo uuid, p_data date)
language plpgsql
as $$
begin
    update tokenn set data = p_data where codigo = p_codigo;
end;
$$;

-- EXCLUSÃO LÓGICA NA TABELA TOKENN
create or replace procedure excluir_tokenn(p_codigo uuid)
language plpgsql
as $$
begin
    update tokenn set status_valido_ou_n = false where codigo = p_codigo;
end;
$$;

-- PROCEDURE DA TABELA PROFISSIONAL
-- INSERÇÃO NA TABELA PROFISSIONAL
create or replace procedure inserir_profissional(p_fk_usuario_id int, p_crn_numero varchar(20), p_crn_regional varchar(10))
language plpgsql
as $$
begin
    insert into profissional (fk_usuario_id, crn_numero, crn_regional)
    values (p_fk_usuario_id, p_crn_numero, p_crn_regional);
end;
$$;

-- ATUALIZAÇÃO NA TABELA PROFISSIONAL
create or replace procedure atualizar_profissional(p_fk_usuario_id int, p_crn_numero varchar(20), p_crn_regional varchar(10))
language plpgsql
as $$
begin
    update profissional
    set crn_numero = p_crn_numero, crn_regional = p_crn_regional
    where fk_usuario_id = p_fk_usuario_id;
end;
$$;

-- EXCLUSÃO LÓGICA NA TABELA PROFISSIONAL
create or replace procedure excluir_profissional(p_fk_usuario_id int)
language plpgsql
as $$
begin
    update usuario set status_ativo_ou_nao = false where id = p_fk_usuario_id;
end;
$$;

-- PROCEDURE DA TABELA PACIENTE
-- INSERÇÃO NA TABELA PACIENTE
create or replace procedure inserir_paciente(p_fk_usuario_id int, p_id_profissional int, p_cpf varchar(11), p_data_nasc date, p_altura decimal(5,2), p_peso decimal(5,2), p_objetivo varchar(255), p_rotina text, p_restricao_alimentar text)
language plpgsql
as $$
begin
    insert into paciente (fk_usuario_id, id_profissional, data_consentimento, cpf, data_nasc, altura, peso, objetivo, rotina, restricao_alimentar)
    values (p_fk_usuario_id, p_id_profissional, current_date, p_cpf, p_data_nasc, p_altura, p_peso, p_objetivo, p_rotina, p_restricao_alimentar);
end;
$$;

-- ATUALIZAÇÃO NA TABELA PACIENTE
create or replace procedure atualizar_paciente(p_fk_usuario_id int, p_altura decimal(5,2), p_peso decimal(5,2), p_objetivo varchar(255), p_rotina text, p_restricao_alimentar text)
language plpgsql
as $$
begin
    update paciente
    set altura = p_altura, peso = p_peso, objetivo = p_objetivo, rotina = p_rotina, restricao_alimentar = p_restricao_alimentar
    where fk_usuario_id = p_fk_usuario_id;
end;
$$;

-- EXCLUSÃO LÓGICA NA TABELA PACIENTE
create or replace procedure excluir_paciente(p_fk_usuario_id int)
language plpgsql
as $$
begin
    update usuario set status_ativo_ou_nao = false where id = p_fk_usuario_id;
end;
$$;

-- PROCEDURE DA TABELA PLANO_ALIMENTAR
-- INSERÇÃO NA TABELA PLANO_ALIMENTAR
create or replace procedure inserir_plano_alimentar(p_id_paciente int, p_caloria_diaria decimal(6,2), p_obs_profissional text)
language plpgsql
as $$
begin
    insert into plano_alimentar (id_paciente, caloria_diaria, obs_profissional, aprovacao, data_aprovacao, status_ativo_ou_nao, data_criacao)
    values (p_id_paciente, p_caloria_diaria, p_obs_profissional, false, null, true, current_date);
end;
$$;

-- ATUALIZAÇÃO NA TABELA PLANO_ALIMENTAR
create or replace procedure atualizar_plano_alimentar(p_id int, p_caloria_diaria decimal(6,2), p_obs_profissional text)
language plpgsql
as $$
begin
    update plano_alimentar
    set caloria_diaria = p_caloria_diaria, obs_profissional = p_obs_profissional
    where id = p_id;
end;
$$;

-- EXCLUSÃO LÓGICA NA TABELA PLANO_ALIMENTAR
create or replace procedure excluir_plano_alimentar(p_id int)
language plpgsql
as $$
begin
    update plano_alimentar set status_ativo_ou_nao = false where id = p_id;
end;
$$;

-- PROCEDURE DA TABELA CONSULTA
-- INSERÇÃO NA TABELA CONSULTA
create or replace procedure inserir_consulta(p_id_paciente int, p_id_profissional int, p_data_hora timestamp, p_observacao text)
language plpgsql
as $$
begin
    insert into consulta (id_paciente, id_profissional, data_hora, observacao)
    values (p_id_paciente, p_id_profissional, p_data_hora, p_observacao);
end;
$$;

-- ATUALIZAÇÃO NA TABELA CONSULTA
create or replace procedure atualizar_consulta(p_id int, p_data_hora timestamp, p_observacao text)
language plpgsql
as $$
begin
    update consulta set data_hora = p_data_hora, observacao = p_observacao where id = p_id;
end;
$$;

-- EXCLUSÃO LÓGICA NA TABELA CONSULTA
create or replace procedure excluir_consulta(p_id int)
language plpgsql
as $$
begin
    update consulta set status_ativo_ou_nao = false where id = p_id;
end;
$$;

-- PROCEDURE DA TABELA ESTIMATIVA_COMP_CORPORAL
-- INSERÇÃO NA TABELA ESTIMATIVA_COMP_CORPORAL
create or replace procedure inserir_estimativa_comp_corporal(p_id_paciente int, p_dataa date, p_altura decimal(5,2), p_peso decimal(5,2), p_tronco decimal(5,2), p_barriga decimal(5,2), p_ante_braco decimal(5,2), p_panturrilha decimal(5,2), p_coxa decimal(5,2), p_braco decimal(5,2))
language plpgsql
as $$
begin
    insert into estimativa_comp_corporal (id_paciente, dataa, altura, peso, tronco, barriga, ante_braco, panturrilha, coxa, braco)
    values (p_id_paciente, p_dataa, p_altura, p_peso, p_tronco, p_barriga, p_ante_braco, p_panturrilha, p_coxa, p_braco);
end;
$$;

-- ATUALIZAÇÃO NA TABELA ESTIMATIVA_COMP_CORPORAL
create or replace procedure atualizar_estimativa_comp_corporal(p_id int, p_altura decimal(5,2), p_peso decimal(5,2), p_tronco decimal(5,2), p_barriga decimal(5,2), p_ante_braco decimal(5,2), p_panturrilha decimal(5,2), p_coxa decimal(5,2), p_braco decimal(5,2))
language plpgsql
as $$
begin
    update estimativa_comp_corporal
    set altura = p_altura, peso = p_peso, tronco = p_tronco, barriga = p_barriga, ante_braco = p_ante_braco, panturrilha = p_panturrilha, coxa = p_coxa, braco = p_braco
    where id = p_id;
end;
$$;

-- EXCLUSÃO LÓGICA NA TABELA ESTIMATIVA_COMP_CORPORAL
create or replace procedure excluir_estimativa_comp_corporal(p_id int)
language plpgsql
as $$
begin
    update estimativa_comp_corporal set status_ativo_ou_nao = false where id = p_id;
end;
$$;

-- PROCEDURE DA TABELA REFEICAO
-- INSERÇÃO NA TABELA REFEICAO
create or replace procedure inserir_refeicao(p_id_plano_alimentar int, p_horario time)
language plpgsql
as $$
begin
    insert into refeicao (id_plano_alimentar, horario) values (p_id_plano_alimentar, p_horario);
end;
$$;

-- ATUALIZAÇÃO NA TABELA REFEICAO
create or replace procedure atualizar_refeicao(p_id int, p_horario time)
language plpgsql
as $$
begin
    update refeicao set horario = p_horario where id = p_id;
end;
$$;

-- EXCLUSÃO LÓGICA NA TABELA REFEICAO
create or replace procedure excluir_refeicao(p_id int)
language plpgsql
as $$
begin
    update refeicao set status_ativo_ou_nao = false where id = p_id;
end;
$$;

-- PROCEDURE DA TABELA FOTO
-- INSERÇÃO NA TABELA FOTO
create or replace procedure inserir_foto(p_id_estimativa int, p_caminho_foto varchar(500))
language plpgsql
as $$
begin
    insert into foto (id_estimativa, caminho_foto) values (p_id_estimativa, p_caminho_foto);
end;
$$;

-- ATUALIZAÇÃO NA TABELA FOTO
create or replace procedure atualizar_foto(p_id int, p_caminho_foto varchar(500))
language plpgsql
as $$
begin
    update foto set caminho_foto = p_caminho_foto where id = p_id;
end;
$$;

-- EXCLUSÃO LÓGICA NA TABELA FOTO
create or replace procedure excluir_foto(p_id int)
language plpgsql
as $$
begin
    update foto set status_ativo_ou_nao = false where id = p_id;
end;
$$;

-- PROCEDURE DA TABELA REGISTRO_ALIMENTO
-- INSERÇÃO NA TABELA REGISTRO_ALIMENTO
create or replace procedure inserir_registro_alimento(p_id_refeicao int, p_id_alimento int, p_caloria_porcao decimal(5,2))
language plpgsql
as $$
begin
    insert into registro_alimento (id_refeicao, id_alimento, caloria_porcao)
    values (p_id_refeicao, p_id_alimento, p_caloria_porcao);
end;
$$;

-- ATUALIZAÇÃO NA TABELA REGISTRO_ALIMENTO
create or replace procedure atualizar_registro_alimento(p_id_refeicao int, p_id_alimento int, p_caloria_porcao decimal(5,2))
language plpgsql
as $$
begin
    update registro_alimento set caloria_porcao = p_caloria_porcao
    where id_refeicao = p_id_refeicao and id_alimento = p_id_alimento;
end;
$$;

-- EXCLUSÃO LÓGICA NA TABELA REGISTRO_ALIMENTO
create or replace procedure excluir_registro_alimento(p_id_refeicao int, p_id_alimento int)
language plpgsql
as $$
begin
    update registro_alimento set status_ativo_ou_nao = false
    where id_refeicao = p_id_refeicao and id_alimento = p_id_alimento;
end;
$$;
