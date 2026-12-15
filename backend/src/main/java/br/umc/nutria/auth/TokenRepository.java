package br.umc.nutria.auth;

import java.util.Optional;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
public class TokenRepository {

    private static final String VALIDO =
            "t.status_valido_ou_n = true and t.data >= current_date - 1";

    private final JdbcClient jdbc;

    public TokenRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    public record InfoToken(int usuarioId, String nome, String perfil, boolean precisaConsentimento) {
    }

    public UUID criar(int usuarioId) {
        jdbc.sql("update tokenn set status_valido_ou_n = false where fk_usuario_id = :id and status_valido_ou_n = true")
                .param("id", usuarioId)
                .update();
        return jdbc.sql("insert into tokenn (data, status_valido_ou_n, fk_usuario_id) values (current_date, true, :id) returning codigo")
                .param("id", usuarioId)
                .query((rs, n) -> rs.getObject("codigo", UUID.class))
                .single();
    }

    public Optional<InfoToken> consultar(UUID codigo) {
        return jdbc.sql("select u.id, u.nome, u.perfil, (u.perfil = 'paciente' and p.data_consentimento is null) as precisa"
                        + " from tokenn t join usuario u on u.id = t.fk_usuario_id"
                        + " left join paciente p on p.fk_usuario_id = u.id"
                        + " where t.codigo = :codigo and u.status_ativo_ou_nao = true and " + VALIDO)
                .param("codigo", codigo)
                .query((rs, n) -> new InfoToken(rs.getInt("id"), rs.getString("nome"), rs.getString("perfil"),
                        rs.getBoolean("precisa")))
                .optional();
    }

    public Optional<Integer> consumir(UUID codigo) {
        return jdbc.sql("update tokenn t set status_valido_ou_n = false where t.codigo = :codigo and " + VALIDO
                        + " and exists (select 1 from usuario u where u.id = t.fk_usuario_id and u.status_ativo_ou_nao = true)"
                        + " returning t.fk_usuario_id")
                .param("codigo", codigo)
                .query((rs, n) -> rs.getInt("fk_usuario_id"))
                .optional();
    }
}
