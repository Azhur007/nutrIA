package br.umc.nutria.plano;

import java.math.BigDecimal;
import java.sql.Date;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
public class PlanoRepository {

    private final JdbcClient jdbc;

    public PlanoRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    public record Plano(int id, BigDecimal caloriaDiaria, String obsProfissional, boolean aprovado,
                        LocalDate dataAprovacao, LocalDate dataCriacao) {
    }

    public record Refeicao(int id, int numero, LocalTime horario) {
    }

    public record Item(int refeicaoId, int alimentoId, String alimento, BigDecimal caloriaPorcao) {
    }

    public Optional<Plano> buscarAtivo(int pacienteId) {
        return jdbc.sql("""
                        select id, caloria_diaria, obs_profissional, aprovacao, data_aprovacao, data_criacao
                        from plano_alimentar
                        where id_paciente = :paciente and status_ativo_ou_nao = true""")
                .param("paciente", pacienteId)
                .query((rs, n) -> {
                    Date aprovacao = rs.getDate("data_aprovacao");
                    return new Plano(rs.getInt("id"), rs.getBigDecimal("caloria_diaria"), rs.getString("obs_profissional"),
                            rs.getBoolean("aprovacao"), aprovacao == null ? null : aprovacao.toLocalDate(),
                            rs.getDate("data_criacao").toLocalDate());
                })
                .optional();
    }

    public Optional<BigDecimal> travarParaAprovacao(int planoId) {
        return jdbc.sql("select caloria_diaria from plano_alimentar where id = :plano and status_ativo_ou_nao = true for update")
                .param("plano", planoId)
                .query(BigDecimal.class)
                .optional();
    }

    public int salvar(int pacienteId, BigDecimal caloriaDiaria, String observacao) {
        return jdbc.sql("""
                        insert into plano_alimentar
                            (id_paciente, caloria_diaria, obs_profissional, aprovacao, data_aprovacao, status_ativo_ou_nao, data_criacao)
                        values (:paciente, :caloria, :obs, false, null, true, current_date)
                        on conflict (id_paciente) do update
                            set caloria_diaria = excluded.caloria_diaria,
                                obs_profissional = excluded.obs_profissional,
                                aprovacao = false,
                                data_aprovacao = null,
                                status_ativo_ou_nao = true
                        returning id""")
                .param("paciente", pacienteId)
                .param("caloria", caloriaDiaria)
                .param("obs", observacao)
                .query(Integer.class)
                .single();
    }

    public void desativarRefeicoes(int planoId) {
        jdbc.sql("""
                        update registro_alimento set status_ativo_ou_nao = false
                        where status_ativo_ou_nao = true
                          and id_refeicao in (select id from refeicao where id_plano_alimentar = :plano)""")
                .param("plano", planoId)
                .update();
        jdbc.sql("update refeicao set status_ativo_ou_nao = false where id_plano_alimentar = :plano and status_ativo_ou_nao = true")
                .param("plano", planoId)
                .update();
    }

    public int inserirRefeicao(int planoId, LocalTime horario) {
        return jdbc.sql("insert into refeicao (id_plano_alimentar, horario) values (:plano, :horario) returning id")
                .param("plano", planoId)
                .param("horario", horario)
                .query(Integer.class)
                .single();
    }

    public void inserirItem(int refeicaoId, int alimentoId, BigDecimal caloriaPorcao) {
        jdbc.sql("insert into registro_alimento (id_refeicao, id_alimento, caloria_porcao) values (:refeicao, :alimento, :porcao)")
                .param("refeicao", refeicaoId)
                .param("alimento", alimentoId)
                .param("porcao", caloriaPorcao)
                .update();
    }

    public List<Refeicao> refeicoes(int planoId) {
        return jdbc.sql("""
                        select id, numero, horario from refeicao
                        where id_plano_alimentar = :plano and status_ativo_ou_nao = true
                        order by horario, id""")
                .param("plano", planoId)
                .query((rs, n) -> new Refeicao(rs.getInt("id"), rs.getInt("numero"), rs.getTime("horario").toLocalTime()))
                .list();
    }

    public List<Item> itens(int planoId) {
        return jdbc.sql("""
                        select ra.id_refeicao, a.id as alimento_id, a.nome, ra.caloria_porcao
                        from registro_alimento ra
                        join refeicao r on r.id = ra.id_refeicao
                        join alimento a on a.id = ra.id_alimento
                        where r.id_plano_alimentar = :plano and r.status_ativo_ou_nao = true and ra.status_ativo_ou_nao = true
                        order by ra.id_refeicao, a.nome""")
                .param("plano", planoId)
                .query((rs, n) -> new Item(rs.getInt("id_refeicao"), rs.getInt("alimento_id"), rs.getString("nome"),
                        rs.getBigDecimal("caloria_porcao")))
                .list();
    }

    public BigDecimal totalCalorias(int planoId) {
        return jdbc.sql("""
                        select coalesce(sum(ra.caloria_porcao), 0)
                        from refeicao r
                        join registro_alimento ra on ra.id_refeicao = r.id
                        where r.id_plano_alimentar = :plano and r.status_ativo_ou_nao = true and ra.status_ativo_ou_nao = true""")
                .param("plano", planoId)
                .query(BigDecimal.class)
                .single();
    }

    public void aprovar(int planoId) {
        jdbc.sql("update plano_alimentar set aprovacao = true, data_aprovacao = current_date where id = :plano")
                .param("plano", planoId)
                .update();
    }
}
