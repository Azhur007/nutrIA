package br.umc.nutria.alimento;

import br.umc.nutria.alimento.AlimentoRepository.Alimento;
import br.umc.nutria.comum.ApiException;
import br.umc.nutria.plano.PlanoDtos;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class AlimentoController {

    private final AlimentoRepository alimentos;

    public AlimentoController(AlimentoRepository alimentos) {
        this.alimentos = alimentos;
    }

    public record NovoAlimento(
            @NotBlank(message = "Informe o nome do alimento.")
            @Size(max = 100, message = "Use no máximo 100 caracteres.")
            @Pattern(regexp = PlanoDtos.NOME_ALIMENTO, message = "Use apenas letras, números e pontuação simples.")
            String nome) {
    }

    @GetMapping("/api/profissional/alimentos")
    public List<Alimento> buscar(@RequestParam(name = "busca", required = false, defaultValue = "") String busca) {
        if (busca.length() > 100) {
            throw ApiException.invalido("Busca muito longa.");
        }
        return alimentos.buscar(busca);
    }

    @PostMapping("/api/profissional/alimentos")
    @ResponseStatus(HttpStatus.CREATED)
    @Transactional
    public Alimento criar(@Valid @RequestBody NovoAlimento dados) {
        String nome = PlanoDtos.normalizarNome(dados.nome());
        if (alimentos.nomeEmUso(nome)) {
            throw ApiException.conflito("Esse alimento já está cadastrado.");
        }
        return new Alimento(alimentos.inserir(nome), nome);
    }
}
