package br.umc.nutria.paciente;

import br.umc.nutria.ia.ComposicaoCorporalService.Composicao;
import br.umc.nutria.plano.PlanoDtos.PlanoView;
import br.umc.nutria.registro.RegistroService.RegistroView;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Past;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public final class PacienteDtos {

    private PacienteDtos() {
    }

    public record PerfilRequest(
            @NotBlank(message = "Informe o nome completo.")
            @Pattern(regexp = "^[\\p{L}][\\p{L} .'-]{1,149}$", message = "Use apenas letras no nome.") String nome,
            @NotBlank(message = "Informe o telefone.")
            @Pattern(regexp = "^[0-9]{10,11}$", message = "Informe o telefone com DDD (10 ou 11 números).") String telefone,
            boolean comandoVoz,
            @Size(max = 255, message = "Use no máximo 255 caracteres.") String objetivo,
            @Size(max = 1000, message = "Use no máximo 1000 caracteres.") String rotina,
            @Size(max = 1000, message = "Use no máximo 1000 caracteres.") String restricaoAlimentar) {
    }

    public record PrimeirosPassosRequest(
            @NotNull(message = "Informe a data de nascimento.") @Past(message = "Data de nascimento inválida.")
            LocalDate dataNasc,
            @NotNull(message = "Informe a altura.") @DecimalMin(value = "0.5", message = "Altura inválida (em metros).")
            @DecimalMax(value = "2.6", message = "Altura inválida (em metros).") @Digits(integer = 1, fraction = 2)
            BigDecimal altura,
            @NotNull(message = "Informe o peso.") @DecimalMin(value = "20", message = "Peso inválido.")
            @DecimalMax(value = "400", message = "Peso inválido.") @Digits(integer = 3, fraction = 2) BigDecimal peso,
            @Size(max = 1000, message = "Use no máximo 1000 caracteres.") String rotina,
            @Size(max = 1000, message = "Use no máximo 1000 caracteres.") String restricaoAlimentar,
            @NotBlank(message = "Conte qual é o seu objetivo.") @Size(max = 255, message = "Use no máximo 255 caracteres.")
            String objetivo) {
    }

    public record PerfilView(int id, String nome, String email, String telefone, String cpf, LocalDate dataNasc,
                             BigDecimal altura, BigDecimal peso, String objetivo, String rotina,
                             String restricaoAlimentar, boolean comandoVoz, LocalDate dataConsentimento,
                             boolean onboardingCompleto) {
    }

    public record HomeView(String nome, BigDecimal pesoAtual, BigDecimal variacaoPeso, BigDecimal metaCalorias,
                           int refeicoes, boolean planoAprovado, LocalDate ultimoRegistro, boolean registroDoMesEnviado,
                           boolean onboardingCompleto, List<RegistroView> registros, PlanoView plano) {
    }

    public record NutricionistaView(String nome, String crn, String email, String telefone, boolean planoAprovado,
                                    LocalDate dataAprovacao, String restricaoAlimentar, LocalDate ultimoRegistro,
                                    Composicao composicao) {
    }
}
