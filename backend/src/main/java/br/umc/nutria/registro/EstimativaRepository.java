package br.umc.nutria.registro;

import java.math.BigDecimal;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
public class EstimativaRepository {

    private final JdbcClient jdbc;

    public EstimativaRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    public record Medidas(BigDecimal altura, BigDecimal peso, BigDecimal tronco, BigDecimal barriga,
                          BigDecimal anteBraco, BigDecimal panturrilha, BigDecimal coxa, BigDecimal braco) {
    }

    public record Estimativa(int id, LocalDate data, Medidas medidas) {
    }

    public record Foto(int id, int estimativaId, String caminho) {
    }

    public List<Estimativa> listar(int pacienteId) {
        return jdbc.sql("""
                        select id, dataa, altura, peso, tronco, barriga, ante_braco, panturrilha, coxa, braco
                        from estimativa_comp_corporal
                        where id_paciente = :paciente and status_ativo_ou_nao = true
                        order by dataa, id""")
                .param("paciente", pacienteId)
                .query(EstimativaRepository::mapear)
                .list();
    }

    public List<Foto> fotos(int pacienteId) {
        return jdbc.sql("""
                        select f.id, f.id_estimativa, f.caminho_foto
                        from foto f
                        join estimativa_comp_corporal e on e.id = f.id_estimativa
                        where e.id_paciente = :paciente and f.status_ativo_ou_nao = true and e.status_ativo_ou_nao = true
                        order by f.id""")
                .param("paciente", pacienteId)
                .query((rs, n) -> new Foto(rs.getInt("id"), rs.getInt("id_estimativa"), rs.getString("caminho_foto")))
                .list();
    }

    public Optional<String> caminhoFoto(int pacienteId, int fotoId) {
        return jdbc.sql("""
                        select f.caminho_foto
                        from foto f
                        join estimativa_comp_corporal e on e.id = f.id_estimativa
                        where f.id = :foto and e.id_paciente = :paciente
                          and f.status_ativo_ou_nao = true and e.status_ativo_ou_nao = true""")
                .param("foto", fotoId)
                .param("paciente", pacienteId)
                .query(String.class)
                .optional();
    }

    public boolean existeNoMesAtual(int pacienteId) {
        return jdbc.sql("""
                        select exists(select 1 from estimativa_comp_corporal
                                      where id_paciente = :paciente
                                        and date_trunc('month', dataa::timestamp) = date_trunc('month', current_date::timestamp))""")
                .param("paciente", pacienteId)
                .query(Boolean.class)
                .single();
    }

    public int inserir(int pacienteId, Medidas m) {
        return jdbc.sql("""
                        insert into estimativa_comp_corporal
                            (id_paciente, dataa, altura, peso, tronco, barriga, ante_braco, panturrilha, coxa, braco)
                        values (:paciente, current_date, :altura, :peso, :tronco, :barriga, :anteBraco, :panturrilha, :coxa, :braco)
                        returning id""")
                .param("paciente", pacienteId)
                .param("altura", m.altura())
                .param("peso", m.peso())
                .param("tronco", m.tronco())
                .param("barriga", m.barriga())
                .param("anteBraco", m.anteBraco())
                .param("panturrilha", m.panturrilha())
                .param("coxa", m.coxa())
                .param("braco", m.braco())
                .query(Integer.class)
                .single();
    }

    public void inserirFoto(int estimativaId, String caminho) {
        jdbc.sql("insert into foto (id_estimativa, caminho_foto) values (:estimativa, :caminho)")
                .param("estimativa", estimativaId)
                .param("caminho", caminho)
                .update();
    }

    private static Estimativa mapear(ResultSet rs, int n) throws SQLException {
        return new Estimativa(
                rs.getInt("id"),
                rs.getDate("dataa").toLocalDate(),
                new Medidas(
                        rs.getBigDecimal("altura"),
                        rs.getBigDecimal("peso"),
                        rs.getBigDecimal("tronco"),
                        rs.getBigDecimal("barriga"),
                        rs.getBigDecimal("ante_braco"),
                        rs.getBigDecimal("panturrilha"),
                        rs.getBigDecimal("coxa"),
                        rs.getBigDecimal("braco")));
    }
}
