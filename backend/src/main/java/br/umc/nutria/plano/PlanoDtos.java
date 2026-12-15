package br.umc.nutria.plano;

import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

public final class PlanoDtos {

    private PlanoDtos() {
    }

    public static final String NOME_ALIMENTO = "^(?=.*[\\p{L}\\p{N}])[\\p{L}\\p{N} ,.()/%'-]+$";

    public static String normalizarNome(String nome) {
        return nome == null ? "" : nome.strip().replaceAll("\\s+", " ");
    }

    public record ItemRequest(
            @NotBlank(message = "Informe o nome do alimento.")
            @Size(max = 100, message = "O nome do alimento deve ter no máximo 100 caracteres.")
            @Pattern(regexp = NOME_ALIMENTO, message = "Use apenas letras, números e pontuação simples no nome do alimento.")
            String alimento,
            @NotNull(message = "Informe as calorias da porção.")
            @DecimalMin(value = "0.01", message = "As calorias da porção devem ser maiores que zero.")
            @DecimalMax(value = "999.99", message = "As calorias da porção devem ser no máximo 999,99.")
            @Digits(integer = 3, fraction = 2, message = "Use até duas casas decimais.")
            BigDecimal caloriaPorcao) {
    }

    public record RefeicaoRequest(
            @NotNull(message = "Informe o horário da refeição.") LocalTime horario,
            @NotNull @Size(min = 1, max = 20, message = "Cada refeição deve ter de 1 a 20 alimentos.")
            List<@Valid @NotNull ItemRequest> itens) {
    }

    public record PlanoRequest(
            @NotNull(message = "Informe a meta de calorias diárias.")
            @DecimalMin(value = "500", message = "A meta diária deve ser de pelo menos 500 kcal.")
            @DecimalMax(value = "9999.99", message = "A meta diária deve ser no máximo 9.999,99 kcal.")
            @Digits(integer = 4, fraction = 2, message = "Use até duas casas decimais.")
            BigDecimal caloriaDiaria,
            @Size(max = 2000, message = "Use no máximo 2000 caracteres.") String obsProfissional,
            @NotNull @Size(min = 1, max = 8, message = "O plano deve ter de 1 a 8 refeições.")
            List<@Valid @NotNull RefeicaoRequest> refeicoes) {
    }

    public record AprovarRequest(
            boolean revisado,
            @Size(max = 500, message = "Use no máximo 500 caracteres.") String observacao) {
    }

    public record ItemView(int alimentoId, String alimento, BigDecimal caloriaPorcao) {
    }

    public record RefeicaoView(int id, int ordem, LocalTime horario, BigDecimal totalCalorias, List<ItemView> itens) {
    }

    public record PlanoView(int id, BigDecimal caloriaDiaria, String obsProfissional, boolean aprovado,
                            LocalDate dataAprovacao, LocalDate dataCriacao, BigDecimal totalCalorias,
                            List<RefeicaoView> refeicoes) {
    }
}
