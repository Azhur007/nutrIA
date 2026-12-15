package br.umc.nutria.comum;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class CpfTest {

    @Test
    void aceitaCpfComDigitosVerificadoresCorretos() {
        assertThat(Cpf.Validador.valido("52601815906")).isTrue();
        assertThat(Cpf.Validador.valido("25276018987")).isTrue();
    }

    @Test
    void recusaCpfInvalido() {
        assertThat(Cpf.Validador.valido("52601815907")).isFalse();
        assertThat(Cpf.Validador.valido("11111111111")).isFalse();
        assertThat(Cpf.Validador.valido("526.018.159-06")).isFalse();
        assertThat(Cpf.Validador.valido("123")).isFalse();
        assertThat(Cpf.Validador.valido(null)).isFalse();
    }
}
