package br.umc.nutria.profissional;

import br.umc.nutria.comum.Cpf;
import br.umc.nutria.consulta.ConsultaRepository.Atualizacao;
import br.umc.nutria.consulta.ConsultaRepository.Consulta;
import br.umc.nutria.ia.ComposicaoCorporalService.Composicao;
import br.umc.nutria.plano.PlanoDtos.PlanoView;
import br.umc.nutria.registro.RegistroService.RegistroView;
import br.umc.nutria.registro.RegistroService.Variacao;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Past;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public final class ProfissionalDtos {

    static final String REGEX_NOME = "^[\\p{L}][\\p{L} .'-]{1,149}$";

    private ProfissionalDtos() {
    }

    public record NovoPacienteRequest(
            @NotBlank(message = "Informe o nome completo.")
            @Pattern(regexp = REGEX_NOME, message = "Use apenas letras no nome.") String nome,
            @NotBlank(message = "Informe o CPF.") @Cpf String cpf,
            @NotNull(message = "Informe a data de nascimento.") @Past(message = "Data de nascimento inválida.")
            LocalDate dataNasc,
            @NotBlank(message = "Informe o e-mail.") @Email(message = "E-mail inválido.") @Size(max = 254) String email,
            @NotBlank(message = "Informe o telefone.")
            @Pattern(regexp = "^[0-9]{10,11}$", message = "Informe o telefone com DDD (10 ou 11 números).") String telefone,
            @Size(max = 255, message = "Use no máximo 255 caracteres.") String objetivo,
            @NotNull(message = "Informe o peso.") @DecimalMin(value = "20", message = "Peso inválido.")
            @DecimalMax(value = "400", message = "Peso inválido.") @Digits(integer = 3, fraction = 2) BigDecimal peso,
            @NotNull(message = "Informe a altura.") @DecimalMin(value = "0.5", message = "Altura inválida (em metros).")
            @DecimalMax(value = "2.6", message = "Altura inválida (em metros).") @Digits(integer = 1, fraction = 2)
            BigDecimal altura) {
    }

    public record NovoProfissionalRequest(
            @NotBlank(message = "Informe o nome completo.")
            @Pattern(regexp = REGEX_NOME, message = "Use apenas letras no nome.") String nome,
            @NotBlank(message = "Informe o e-mail.") @Email(message = "E-mail inválido.") @Size(max = 254) String email,
            @NotBlank(message = "Informe o telefone.")
            @Pattern(regexp = "^[0-9]{10,11}$", message = "Informe o telefone com DDD (10 ou 11 números).") String telefone,
            @NotBlank(message = "Informe o número do CRN.")
            @Pattern(regexp = "^[0-9]{3,10}$", message = "O número do CRN deve ter apenas dígitos.") String crnNumero,
            @NotBlank(message = "Informe a regional do CRN.")
            @Pattern(regexp = "^CRN-[0-9]{1,2}$", message = "Use o formato CRN-3.") String crnRegional) {
    }

    public record NovaConsultaRequest(
            @NotNull(message = "Informe a data e o horário.") LocalDateTime dataHora,
            @Size(max = 1000, message = "Use no máximo 1000 caracteres.") String observacao) {
    }

    public record PacienteItem(int id, String nome, String email, String objetivo, String status,
                               LocalDate ultimoRegistro, boolean consentimento) {
    }

    public record PainelView(int totalPacientes, int emAcompanhamento, int avaliacoesPendentes, int aguardandoEnvio,
                             List<PacienteItem> pacientes, List<Atualizacao> atualizacoes) {
    }

    public record PacienteDetalheView(int id, String nome, String email, String telefone, String cpf,
                                      LocalDate dataNasc, Integer idade, BigDecimal altura, BigDecimal peso,
                                      String objetivo, String rotina, String restricaoAlimentar,
                                      LocalDate dataConsentimento, String status, List<RegistroView> registros,
                                      Composicao composicao, Variacao variacao, PlanoView plano,
                                      List<Consulta> consultas) {
    }

    public record CriadoResponse(int id) {
    }
}
