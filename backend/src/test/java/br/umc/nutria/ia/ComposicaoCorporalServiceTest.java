package br.umc.nutria.ia;

import static org.assertj.core.api.Assertions.assertThat;

import br.umc.nutria.registro.EstimativaRepository.Medidas;
import java.math.BigDecimal;
import org.junit.jupiter.api.Test;

class ComposicaoCorporalServiceTest {

    @Test
    void calculaImcERelacaoCinturaAltura() {
        Medidas m = new Medidas(new BigDecimal("1.65"), new BigDecimal("72.40"), new BigDecimal("96"),
                new BigDecimal("84"), new BigDecimal("25"), new BigDecimal("36"), new BigDecimal("58"),
                new BigDecimal("29.5"));
        ComposicaoCorporalService.Composicao c = ComposicaoCorporalService.calcularLocal(m);
        assertThat(c.imc()).isEqualByComparingTo("26.59");
        assertThat(c.classificacaoImc()).isEqualTo("Sobrepeso");
        assertThat(c.relacaoCinturaAltura()).isEqualByComparingTo("0.51");
        assertThat(c.riscoCinturaAltura()).isEqualTo("Atenção");
        assertThat(c.aviso()).contains("Não constituem diagnóstico");
    }
}
