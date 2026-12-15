package br.umc.nutria.profissional;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class ProfissionalServiceTest {

    @Test
    void derivaStatusDoPaciente() {
        assertThat(ProfissionalService.status(false, false, false)).isEqualTo("AGUARDANDO_ENVIO");
        assertThat(ProfissionalService.status(true, false, false)).isEqualTo("AVALIACAO_PENDENTE");
        assertThat(ProfissionalService.status(true, true, false)).isEqualTo("AVALIACAO_PENDENTE");
        assertThat(ProfissionalService.status(true, true, true)).isEqualTo("EM_ACOMPANHAMENTO");
    }

    @Test
    void mascaraCpf() {
        assertThat(ProfissionalService.mascararCpf("52601815906")).isEqualTo("***.018.159-**");
        assertThat(ProfissionalService.mascararCpf(null)).isNull();
    }
}
