package br.umc.nutria.usuario;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Optional;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
public class UsuarioRepository {

    private static final String COLUNAS =
            "id, nome, email, senha, telefone, perfil, comando_voz, status_ativo_ou_nao";

    private final JdbcClient jdbc;

    public UsuarioRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    public Optional<Usuario> buscarPorEmail(String email) {
        return jdbc.sql("select " + COLUNAS + " from usuario where lower(email) = lower(:email)")
                .param("email", email)
                .query(UsuarioRepository::mapear)
                .optional();
    }

    public Optional<Usuario> buscarPorId(int id) {
        return jdbc.sql("select " + COLUNAS + " from usuario where id = :id")
                .param("id", id)
                .query(UsuarioRepository::mapear)
                .optional();
    }

    public boolean emailEmUso(String email) {
        return jdbc.sql("select exists(select 1 from usuario where lower(email) = lower(:email))")
                .param("email", email)
                .query(Boolean.class)
                .single();
    }

    public int inserir(String nome, String email, String senhaHash, String telefone, Perfil perfil) {
        return jdbc.sql("""
                        insert into usuario (comando_voz, nome, email, senha, telefone, perfil, status_ativo_ou_nao)
                        values (false, :nome, :email, :senha, :telefone, :perfil, true)
                        returning id""")
                .param("nome", nome)
                .param("email", email)
                .param("senha", senhaHash)
                .param("telefone", telefone)
                .param("perfil", perfil.valorBanco())
                .query(Integer.class)
                .single();
    }

    public void atualizarSenha(int id, String senhaHash) {
        jdbc.sql("update usuario set senha = :senha where id = :id")
                .param("senha", senhaHash)
                .param("id", id)
                .update();
    }

    public void atualizarDados(int id, String nome, String telefone, boolean comandoVoz) {
        jdbc.sql("update usuario set nome = :nome, telefone = :telefone, comando_voz = :voz where id = :id")
                .param("nome", nome)
                .param("telefone", telefone)
                .param("voz", comandoVoz)
                .param("id", id)
                .update();
    }

    public void alterarSituacao(int id, boolean ativo) {
        jdbc.sql("update usuario set status_ativo_ou_nao = :ativo where id = :id")
                .param("ativo", ativo)
                .param("id", id)
                .update();
    }

    private static Usuario mapear(ResultSet rs, int linha) throws SQLException {
        return new Usuario(
                rs.getInt("id"),
                rs.getString("nome"),
                rs.getString("email"),
                rs.getString("senha"),
                rs.getString("telefone"),
                Perfil.doBanco(rs.getString("perfil")),
                rs.getBoolean("comando_voz"),
                rs.getBoolean("status_ativo_ou_nao"));
    }
}
