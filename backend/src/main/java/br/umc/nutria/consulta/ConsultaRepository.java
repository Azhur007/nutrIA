package br.umc.nutria.consulta;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
public class ConsultaRepository {

    private final JdbcClient jdbc;

    public ConsultaRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    public record Consulta(int id, LocalDateTime dataHora, String observacao) {
    }

    public record Atualizacao(int pacienteId, String paciente, String tipo, LocalDate data) {
    }

    public List<Consulta> listar(int pacienteId, int profissionalId) {
        return jdbc.sql("""
                        select id, data_hora, observacao from consulta
                        where id_paciente = :paciente and id_profissional = :profissional and status_ativo_ou_nao = true
                        order by data_hora desc""")
                .param("paciente", pacienteId)
                .param("profissional", profissionalId)
                .query((rs, n) -> new Consulta(rs.getInt("id"), rs.getTimestamp("data_hora").toLocalDateTime(),
                        rs.getString("observacao")))
                .list();
    }

    public int inserir(int pacienteId, int profissionalId, LocalDateTime dataHora, String observacao) {
        return jdbc.sql("""
                        insert into consulta (id_paciente, id_profissional, data_hora, observacao)
                        values (:paciente, :profissional, :dataHora, :observacao)
                        returning id""")
                .param("paciente", pacienteId)
                .param("profissional", profissionalId)
                .param("dataHora", dataHora)
                .param("observacao", observacao)
                .query(Integer.class)
                .single();
    }

    public List<Atualizacao> ultimasAtualizacoes(int profissionalId) {
        return jdbc.sql("""
                        select paciente_id, paciente, tipo, quando from (
                            select u.id as paciente_id, u.nome as paciente, 'REGISTRO' as tipo, e.dataa as quando, e.id as ordem
                            from estimativa_comp_corporal e
                            join paciente p on p.fk_usuario_id = e.id_paciente
                            join usuario u on u.id = p.fk_usuario_id
                            where p.id_profissional = :profissional and e.status_ativo_ou_nao = true
                              and u.status_ativo_ou_nao = true and p.status_ativo_ou_nao = true
                            union all
                            select u.id, u.nome, 'CONSULTA', c.data_hora::date, c.id
                            from consulta c
                            join paciente p on p.fk_usuario_id = c.id_paciente
                            join usuario u on u.id = p.fk_usuario_id
                            where c.id_profissional = :profissional and c.status_ativo_ou_nao = true
                              and u.status_ativo_ou_nao = true and p.status_ativo_ou_nao = true
                        ) eventos
                        order by quando desc, ordem desc
                        limit 8""")
                .param("profissional", profissionalId)
                .query((rs, n) -> new Atualizacao(rs.getInt("paciente_id"), rs.getString("paciente"), rs.getString("tipo"),
                        rs.getDate("quando").toLocalDate()))
                .list();
    }
}
