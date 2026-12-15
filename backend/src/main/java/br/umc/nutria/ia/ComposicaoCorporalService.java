package br.umc.nutria.ia;

import br.umc.nutria.config.NutriaProperties;
import br.umc.nutria.registro.EstimativaRepository.Medidas;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

/**
 * Consulta o serviço de cálculo (Python) para os indicadores corporais (IMC e relação cintura/altura).
 * Se o serviço não estiver configurado ou não responder, aplica as mesmas fórmulas localmente.
 */
@Service
public class ComposicaoCorporalService {

    public static final String AVISO =
            "Indicadores calculados automaticamente (IMC e relação cintura/altura), apenas para acompanhamento. Não constituem diagnóstico clínico.";

    private static final Logger log = LoggerFactory.getLogger(ComposicaoCorporalService.class);

    public record Composicao(BigDecimal imc, String classificacaoImc, BigDecimal relacaoCinturaAltura,
                             String riscoCinturaAltura, String fonte, String aviso) {
    }

    record Pedido(BigDecimal altura, BigDecimal peso, BigDecimal barriga) {
    }

    private final RestClient cliente;
    private final String chave;

    public ComposicaoCorporalService(NutriaProperties propriedades) {
        SimpleClientHttpRequestFactory fabrica = new SimpleClientHttpRequestFactory();
        fabrica.setConnectTimeout(Duration.ofSeconds(2));
        fabrica.setReadTimeout(Duration.ofSeconds(3));
        this.cliente = RestClient.builder()
                .baseUrl(propriedades.ia().url())
                .requestFactory(fabrica)
                .build();
        this.chave = propriedades.ia().chave();
    }

    public Optional<Composicao> estimar(Medidas medidas) {
        if (medidas == null || medidas.altura() == null || medidas.peso() == null || medidas.barriga() == null) {
            return Optional.empty();
        }
        if (chave != null && !chave.isBlank()) {
            try {
                Composicao resposta = cliente.post()
                        .uri("/v1/composicao")
                        .header("X-Chave-Interna", chave)
                        .contentType(MediaType.APPLICATION_JSON)
                        .body(new Pedido(medidas.altura(), medidas.peso(), medidas.barriga()))
                        .retrieve()
                        .body(Composicao.class);
                if (resposta != null && resposta.imc() != null) {
                    return Optional.of(resposta);
                }
            } catch (RestClientException e) {
                log.warn("Serviço de IA indisponível ({}); usando cálculo local.", e.getClass().getSimpleName());
            }
        }
        return Optional.of(calcularLocal(medidas));
    }

    static Composicao calcularLocal(Medidas m) {
        BigDecimal altura = m.altura();
        BigDecimal imc = m.peso().divide(altura.multiply(altura), 2, RoundingMode.HALF_UP);
        BigDecimal rcest = m.barriga().divide(altura.multiply(BigDecimal.valueOf(100)), 2, RoundingMode.HALF_UP);
        return new Composicao(imc, classificarImc(imc), rcest, classificarRcest(rcest), "local", AVISO);
    }

    static String classificarImc(BigDecimal imc) {
        double v = imc.doubleValue();
        if (v < 18.5) {
            return "Abaixo do peso";
        }
        if (v < 25) {
            return "Peso adequado";
        }
        if (v < 30) {
            return "Sobrepeso";
        }
        if (v < 35) {
            return "Obesidade grau I";
        }
        if (v < 40) {
            return "Obesidade grau II";
        }
        return "Obesidade grau III";
    }

    static String classificarRcest(BigDecimal rcest) {
        double v = rcest.doubleValue();
        if (v < 0.5) {
            return "Adequada";
        }
        if (v < 0.6) {
            return "Atenção";
        }
        return "Elevada";
    }
}
