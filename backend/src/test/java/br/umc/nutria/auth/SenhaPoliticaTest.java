package br.umc.nutria.auth;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import br.umc.nutria.comum.ApiException;
import org.junit.jupiter.api.Test;

class SenhaPoliticaTest {

    @Test
    void aceitaSenhaForte() {
        assertThatCode(() -> SenhaPolitica.validar("Verde@Folha42", "mariana@email.com")).doesNotThrowAnyException();
    }

    @Test
    void recusaSenhasFracas() {
        assertThatThrownBy(() -> SenhaPolitica.validar("abc1", null)).isInstanceOf(ApiException.class);
        assertThatThrownBy(() -> SenhaPolitica.validar("somenteletras", null)).isInstanceOf(ApiException.class);
        assertThatThrownBy(() -> SenhaPolitica.validar("12345678", null)).isInstanceOf(ApiException.class);
        assertThatThrownBy(() -> SenhaPolitica.validar("Senha123", null)).isInstanceOf(ApiException.class);
        assertThatThrownBy(() -> SenhaPolitica.validar("mariana2026", "mariana@email.com")).isInstanceOf(ApiException.class);
    }

    @Test
    void recusaSenhaAcimaDoLimiteDoBcrypt() {
        assertThatThrownBy(() -> SenhaPolitica.validar("ç".repeat(40) + "1a", null)).isInstanceOf(ApiException.class);
        assertThatThrownBy(() -> SenhaPolitica.validar("a1".repeat(33), null)).isInstanceOf(ApiException.class);
    }
}
