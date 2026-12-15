-- Migração gerada a partir do script oficial banco_documentação (sem alterações no conteúdo).

create table usuario(
comando_voz bool not null,
id serial primary key unique,
nome varchar(150) not null,
email varchar(254) not null unique,
senha varchar(255) not null,
telefone varchar(20) not null,
perfil varchar(150) not null check (perfil in ('profissional', 'paciente')),
status_ativo_ou_nao bool not null default true,
unique (id, perfil)
);
create unique index usuario_email_minusculo
on usuario(lower(email));--Índice que torna todas as letras dos emails inseridos minúsculas e não permite 2 inserções 
--de emails iguais para ser impossível existir 2 ou mais emails iguais no banco 

create table alimento(
nome varchar(100) not null,
id serial primary key,
status_ativo_ou_nao bool not null default true
);

create table tokenn(
data date not null,
codigo uuid primary key default gen_random_uuid(),
status_valido_ou_n bool not null,
fk_usuario_id int not null,
foreign key (fk_usuario_id) references usuario(id)
);

create table profissional(
perfil varchar(20) not null default  'profissional' check (perfil='profissional'),
crn_numero varchar(20) not null,
crn_regional varchar(10) not null,
fk_usuario_id int primary key,
status_ativo_ou_nao bool not null default true,
unique (crn_numero, crn_regional),
foreign key (fk_usuario_id, perfil) references usuario(id, perfil) 
);

create table paciente(
id_profissional int,
perfil varchar(20) not null default 'paciente' check (perfil = 'paciente'),
data_consentimento date ,
cpf varchar(11) not null unique check (cpf ~ '^[0-9]{11}$'),
data_nasc date,
altura decimal(5,2) check (altura>0),
peso decimal(5,2) check (peso>0),
objetivo varchar(255),
rotina text,
restricao_alimentar text,
fk_usuario_id int primary key,
status_ativo_ou_nao bool not null default true,
unique (fk_usuario_id, id_profissional),
foreign key (fk_usuario_id, perfil) references usuario(id, perfil),
foreign key (id_profissional) references profissional(fk_usuario_id)
);

create table plano_alimentar(
id serial primary key,
obs_profissional text,
caloria_diaria decimal(6,2) not null check (caloria_diaria>0),
data_aprovacao date,
aprovacao bool not null,
status_ativo_ou_nao bool not null default true,
data_criacao date not null,
id_paciente int not null,
unique (id_paciente),
check (aprovacao =(data_aprovacao is not null)),
foreign key (id_paciente) references paciente(fk_usuario_id)
);

create table consulta(
id serial primary key,
observacao text,
data_hora timestamp not null,
id_profissional int not null,
id_paciente int not null,
status_ativo_ou_nao bool not null default true,
foreign key (id_profissional) references profissional(fk_usuario_id),
foreign key (id_paciente, id_profissional) references paciente(fk_usuario_id, id_profissional)
);

create table estimativa_comp_corporal(
id serial primary key,
dataa date not null,
altura decimal(5,2) not null check (altura>0),
peso decimal(5,2) not null check (peso>0),
tronco decimal(5,2) not null check (tronco>0),
barriga decimal(5,2) not null check (barriga>0),
ante_braco decimal(5,2) not null check (ante_braco>0),
panturrilha decimal(5,2) not null check (panturrilha>0),
coxa decimal(5,2) not null check (coxa>0),
braco decimal(5,2) not null check (braco>0),
status_ativo_ou_nao bool not null default true,
id_paciente int not null,
unique (id_paciente, dataa),
foreign key (id_paciente) references paciente(fk_usuario_id)
);
create unique index uma_estimativa_por_mes 
on estimativa_comp_corporal(id_paciente, date_trunc('month', dataa::timestamp));--Índice feito para fazer o banco recusar a entrada de mais de uma estimativa 
--corporal antes do mês virar, oq faz isso funcionar é o unique que faz o banco recusar datas repetidas e o date_trunc que corta o dia da data, 
--tornando impossivel ela se repetir até o próximo mês 

create table refeicao(
numero serial not null,
horario time not null,
id serial primary key not null, 
id_plano_alimentar int not null,
status_ativo_ou_nao bool not null default true,
foreign key (id_plano_alimentar) references plano_alimentar(id)
);

create table foto(
id serial primary key,
caminho_foto varchar(500) not null,
id_estimativa int not null,
status_ativo_ou_nao bool not null default true,
foreign key (id_estimativa) references estimativa_comp_corporal(id)
);

create table registro_alimento(
caloria_porcao decimal(5,2) check (caloria_porcao>0),
id_refeicao int not null,
id_alimento int not null,
status_ativo_ou_nao bool not null default true,
primary key(id_refeicao, id_alimento),
foreign key (id_refeicao) references refeicao(id),
foreign key (id_alimento) references alimento(id)
);
