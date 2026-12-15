package br.umc.nutria.auth;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;
import org.junit.jupiter.api.Test;

class LimitadorTentativasTest {

    @Test
    void bloqueiaAposOLimiteEDesbloqueiaAoLimpar() {
        LimitadorTentativas limitador = new LimitadorTentativas();
        Duration janela = Duration.ofMinutes(15);
        for (int i = 0; i < 5; i++) {
            assertThat(limitador.excedeu("chave", 5, janela)).isFalse();
            limitador.registrar("chave", janela);
        }
        assertThat(limitador.excedeu("chave", 5, janela)).isTrue();
        assertThat(limitador.excedeu("outra", 5, janela)).isFalse();
        limitador.limpar("chave");
        assertThat(limitador.excedeu("chave", 5, janela)).isFalse();
    }

    @Test
    void janelaExpiradaNaoBloqueia() {
        LimitadorTentativas limitador = new LimitadorTentativas();
        for (int i = 0; i < 10; i++) {
            limitador.registrar("chave", Duration.ZERO);
        }
        assertThat(limitador.excedeu("chave", 5, Duration.ofMillis(-1))).isFalse();
    }
}
