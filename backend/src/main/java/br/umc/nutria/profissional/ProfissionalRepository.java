package br.umc.nutria.profissional;

import java.util.List;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
public class ProfissionalRepository {

    private final JdbcClient jdbc;

    public ProfissionalRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    public record MembroEquipe(int id, String nome, String email, String crnNumero, String crnRegional, boolean ativo,
                               int pacientes) {
    }

    public void inserir(int usuarioId, String crnNumero, String crnRegional) {
        jdbc.sql("insert into profissional (fk_usuario_id, crn_numero, crn_regional) values (:usuario, :numero, :regional)")
                .param("usuario", usuarioId)
                .param("numero", crnNumero)
                .param("regional", crnRegional)
                .update();
    }

    public boolean crnEmUso(String crnNumero, String crnRegional) {
        return jdbc.sql("select exists(select 1 from profissional where crn_numero = :numero and crn_regional = :regional)")
                .param("numero", crnNumero)
                .param("regional", crnRegional)
                .query(Boolean.class)
                .single();
    }

    public List<MembroEquipe> equipe() {
        return jdbc.sql("""
                        select u.id, u.nome, u.email, pr.crn_numero, pr.crn_regional,
                               (u.status_ativo_ou_nao and pr.status_ativo_ou_nao) as ativo,
                               (select count(*) from paciente p join usuario up on up.id = p.fk_usuario_id
                                 where p.id_profissional = pr.fk_usuario_id
                                   and up.status_ativo_ou_nao = true and p.status_ativo_ou_nao = true) as pacientes
                        from profissional pr
                        join usuario u on u.id = pr.fk_usuario_id
                        order by u.nome""")
                .query((rs, n) -> new MembroEquipe(rs.getInt("id"), rs.getString("nome"), rs.getString("email"),
                        rs.getString("crn_numero"), rs.getString("crn_regional"), rs.getBoolean("ativo"),
                        rs.getInt("pacientes")))
                .list();
    }

    public record Indicadores(long profissionaisAtivos, long pacientesAtivos, long planosAprovados, long planosPendentes,
                              long consultasAtivas, long estimativasAtivas) {
    }

    public Indicadores indicadoresGerais() {
        return jdbc.sql("""
                        select profissionais_ativos, pacientes_ativos, planos_aprovados, planos_pendentes,
                               consultas_ativas, estimativas_ativas
                        from v_painel_geral""")
                .query((rs, n) -> new Indicadores(rs.getLong("profissionais_ativos"), rs.getLong("pacientes_ativos"),
                        rs.getLong("planos_aprovados"), rs.getLong("planos_pendentes"), rs.getLong("consultas_ativas"),
                        rs.getLong("estimativas_ativas")))
                .single();
    }
}
