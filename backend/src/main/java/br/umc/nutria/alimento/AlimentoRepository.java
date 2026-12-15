package br.umc.nutria.alimento;

import br.umc.nutria.paciente.PacienteRepository;
import java.util.Collection;
import java.util.List;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
public class AlimentoRepository {

    private final JdbcClient jdbc;

    public AlimentoRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    public record Alimento(int id, String nome) {
    }

    public List<Alimento> buscar(String termo) {
        String limpo = termo == null ? "" : termo.trim();
        return jdbc.sql("""
                        select id, nome from alimento
                        where status_ativo_ou_nao = true and (:termo = '' or nome ilike :padrao)
                        order by nome
                        limit 50""")
                .param("termo", limpo)
                .param("padrao", "%" + PacienteRepository.escaparLike(limpo) + "%")
                .query((rs, n) -> new Alimento(rs.getInt("id"), rs.getString("nome")))
                .list();
    }

    public boolean nomeEmUso(String nome) {
        return jdbc.sql("select exists(select 1 from alimento where lower(nome) = lower(:nome) and status_ativo_ou_nao = true)")
                .param("nome", nome.trim())
                .query(Boolean.class)
                .single();
    }

    public int inserir(String nome) {
        return jdbc.sql("insert into alimento (nome) values (:nome) returning id")
                .param("nome", nome.trim())
                .query(Integer.class)
                .single();
    }

    /** Devolve o id do alimento ativo com esse nome (sem diferenciar maiúsculas) ou cadastra um novo. */
    public int obterOuCriar(String nome) {
        jdbc.sql("select pg_advisory_xact_lock(hashtext(lower(:nome)))").param("nome", nome).query((rs, n) -> 1).list();
        return jdbc.sql("select id from alimento where lower(nome) = lower(:nome) and status_ativo_ou_nao = true order by id limit 1")
                .param("nome", nome)
                .query(Integer.class)
                .optional()
                .orElseGet(() -> inserir(nome));
    }

    public int contarAtivos(Collection<Integer> ids) {
        if (ids.isEmpty()) {
            return 0;
        }
        return jdbc.sql("select count(*) from alimento where status_ativo_ou_nao = true and id in (:ids)")
                .param("ids", ids)
                .query(Integer.class)
                .single();
    }
}
