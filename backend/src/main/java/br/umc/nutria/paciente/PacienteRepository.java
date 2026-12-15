package br.umc.nutria.paciente;

import java.math.BigDecimal;
import java.sql.Date;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
public class PacienteRepository {

    private static final String DETALHE = """
            select u.id, u.nome, u.email, u.telefone, u.comando_voz, p.cpf, p.data_nasc, p.altura, p.peso,
                   p.objetivo, p.rotina, p.restricao_alimentar, p.data_consentimento, p.id_profissional
            from paciente p
            join usuario u on u.id = p.fk_usuario_id
            where u.status_ativo_ou_nao = true and p.status_ativo_ou_nao = true
            """;

    private final JdbcClient jdbc;

    public PacienteRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    public record PacienteResumo(int id, String nome, String email, String objetivo, boolean temPlano,
                                 boolean planoAprovado, LocalDate ultimoRegistro, LocalDate dataConsentimento) {
    }

    public record PacienteDados(int id, String nome, String email, String telefone, boolean comandoVoz, String cpf,
                                LocalDate dataNasc, BigDecimal altura, BigDecimal peso, String objetivo, String rotina,
                                String restricaoAlimentar, LocalDate dataConsentimento, Integer profissionalId) {
    }

    public record Nutricionista(String nome, String email, String telefone, String crnNumero, String crnRegional) {
    }

    public void registrarConsentimento(int pacienteId) {
        jdbc.sql("update paciente set data_consentimento = current_date where fk_usuario_id = :id and data_consentimento is null")
                .param("id", pacienteId)
                .update();
    }

    public boolean cpfEmUso(String cpf) {
        return jdbc.sql("select exists(select 1 from paciente where cpf = :cpf)")
                .param("cpf", cpf)
                .query(Boolean.class)
                .single();
    }

    public void inserir(int usuarioId, int profissionalId, String cpf, LocalDate dataNasc, BigDecimal altura,
                        BigDecimal peso, String objetivo) {
        jdbc.sql("""
                        insert into paciente (fk_usuario_id, id_profissional, cpf, data_nasc, altura, peso, objetivo)
                        values (:usuario, :profissional, :cpf, :nasc, :altura, :peso, :objetivo)""")
                .param("usuario", usuarioId)
                .param("profissional", profissionalId)
                .param("cpf", cpf)
                .param("nasc", dataNasc)
                .param("altura", altura)
                .param("peso", peso)
                .param("objetivo", objetivo)
                .update();
    }

    public List<PacienteResumo> listarDoProfissional(int profissionalId, String busca) {
        String termo = busca == null ? "" : busca.trim();
        return jdbc.sql("""
                        select u.id, u.nome, u.email, p.objetivo, p.data_consentimento,
                               (pa.id is not null) as tem_plano,
                               coalesce(pa.aprovacao, false) as plano_aprovado,
                               (select max(e.dataa) from estimativa_comp_corporal e
                                 where e.id_paciente = p.fk_usuario_id and e.status_ativo_ou_nao = true) as ultimo_registro
                        from paciente p
                        join usuario u on u.id = p.fk_usuario_id
                        left join plano_alimentar pa on pa.id_paciente = p.fk_usuario_id and pa.status_ativo_ou_nao = true
                        where p.id_profissional = :profissional
                          and u.status_ativo_ou_nao = true and p.status_ativo_ou_nao = true
                          and (:termo = '' or u.nome ilike :padrao or u.email ilike :padrao)
                        order by u.nome""")
                .param("profissional", profissionalId)
                .param("termo", termo)
                .param("padrao", "%" + escaparLike(termo) + "%")
                .query((rs, n) -> new PacienteResumo(
                        rs.getInt("id"),
                        rs.getString("nome"),
                        rs.getString("email"),
                        rs.getString("objetivo"),
                        rs.getBoolean("tem_plano"),
                        rs.getBoolean("plano_aprovado"),
                        data(rs, "ultimo_registro"),
                        data(rs, "data_consentimento")))
                .list();
    }

    public Optional<PacienteDados> buscarDoProfissional(int profissionalId, int pacienteId) {
        return jdbc.sql(DETALHE + " and p.fk_usuario_id = :paciente and p.id_profissional = :profissional")
                .param("paciente", pacienteId)
                .param("profissional", profissionalId)
                .query(PacienteRepository::mapearDados)
                .optional();
    }

    public Optional<PacienteDados> buscar(int pacienteId) {
        return jdbc.sql(DETALHE + " and p.fk_usuario_id = :paciente")
                .param("paciente", pacienteId)
                .query(PacienteRepository::mapearDados)
                .optional();
    }

    public void atualizarDadosClinicos(int pacienteId, LocalDate dataNasc, BigDecimal altura, BigDecimal peso,
                                       String objetivo, String rotina, String restricaoAlimentar) {
        jdbc.sql("""
                        update paciente set data_nasc = :nasc, altura = :altura, peso = :peso, objetivo = :objetivo,
                               rotina = :rotina, restricao_alimentar = :restricao
                        where fk_usuario_id = :id""")
                .param("nasc", dataNasc)
                .param("altura", altura)
                .param("peso", peso)
                .param("objetivo", objetivo)
                .param("rotina", rotina)
                .param("restricao", restricaoAlimentar)
                .param("id", pacienteId)
                .update();
    }

    public void atualizarPeso(int pacienteId, BigDecimal altura, BigDecimal peso) {
        jdbc.sql("update paciente set altura = :altura, peso = :peso where fk_usuario_id = :id")
                .param("altura", altura)
                .param("peso", peso)
                .param("id", pacienteId)
                .update();
    }

    public void desativar(int pacienteId) {
        jdbc.sql("update paciente set status_ativo_ou_nao = false where fk_usuario_id = :id")
                .param("id", pacienteId)
                .update();
    }

    public Optional<Nutricionista> nutricionistaDe(int pacienteId) {
        return jdbc.sql("""
                        select u.nome, u.email, u.telefone, pr.crn_numero, pr.crn_regional
                        from paciente p
                        join profissional pr on pr.fk_usuario_id = p.id_profissional
                        join usuario u on u.id = pr.fk_usuario_id
                        where p.fk_usuario_id = :paciente and u.status_ativo_ou_nao = true""")
                .param("paciente", pacienteId)
                .query((rs, n) -> new Nutricionista(rs.getString("nome"), rs.getString("email"),
                        rs.getString("telefone"), rs.getString("crn_numero"), rs.getString("crn_regional")))
                .optional();
    }

    public static String escaparLike(String termo) {
        return termo.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
    }

    static LocalDate data(ResultSet rs, String coluna) throws SQLException {
        Date valor = rs.getDate(coluna);
        return valor == null ? null : valor.toLocalDate();
    }

    private static PacienteDados mapearDados(ResultSet rs, int n) throws SQLException {
        int profissional = rs.getInt("id_profissional");
        Integer profissionalId = rs.wasNull() ? null : profissional;
        return new PacienteDados(
                rs.getInt("id"),
                rs.getString("nome"),
                rs.getString("email"),
                rs.getString("telefone"),
                rs.getBoolean("comando_voz"),
                rs.getString("cpf"),
                data(rs, "data_nasc"),
                rs.getBigDecimal("altura"),
                rs.getBigDecimal("peso"),
                rs.getString("objetivo"),
                rs.getString("rotina"),
                rs.getString("restricao_alimentar"),
                data(rs, "data_consentimento"),
                profissionalId);
    }
}
