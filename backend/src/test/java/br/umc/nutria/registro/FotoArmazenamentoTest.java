package br.umc.nutria.registro;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import br.umc.nutria.comum.ApiException;
import br.umc.nutria.config.NutriaProperties;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.mock.web.MockMultipartFile;

class FotoArmazenamentoTest {

    @TempDir
    Path pasta;

    private FotoArmazenamento armazenamento() {
        return new FotoArmazenamento(new NutriaProperties("http://localhost:3000", pasta.toString(), false,
                new NutriaProperties.Mail("log", "teste@nutria.local"), new NutriaProperties.Ia("http://localhost:8000", "")));
    }

    private static byte[] imagem(String formato, int largura, int altura) throws Exception {
        ByteArrayOutputStream saida = new ByteArrayOutputStream();
        ImageIO.write(new BufferedImage(largura, altura, BufferedImage.TYPE_INT_RGB), formato, saida);
        return saida.toByteArray();
    }

    @Test
    void salvaPngComoJpegComNomeAleatorio() throws Exception {
        FotoArmazenamento a = armazenamento();
        String caminho = a.salvar(new MockMultipartFile("f", "../../etc/passwd.png", "image/png", imagem("png", 400, 600)), "frente");
        assertThat(caminho).startsWith("fotos/").endsWith("_frente.jpg").doesNotContain("passwd");
        assertThat(a.abrir(caminho)).isPresent();
        byte[] gravado = Files.readAllBytes(pasta.resolve(caminho));
        assertThat(gravado[0] & 0xFF).isEqualTo(0xFF);
        assertThat(gravado[1] & 0xFF).isEqualTo(0xD8);
    }

    @Test
    void recusaArquivoQueNaoEImagem() {
        FotoArmazenamento a = armazenamento();
        byte[] falso = "<script>alert(1)</script>".getBytes();
        assertThatThrownBy(() -> a.salvar(new MockMultipartFile("f", "x.jpg", "image/jpeg", falso), "frente"))
                .isInstanceOf(ApiException.class);
    }

    @Test
    void recusaImagemPequenaDemais() throws Exception {
        FotoArmazenamento a = armazenamento();
        assertThatThrownBy(() -> a.salvar(new MockMultipartFile("f", "x.png", "image/png", imagem("png", 50, 50)), "costas"))
                .isInstanceOf(ApiException.class);
    }

    @Test
    void naoAbreCaminhosForaDaPastaDeFotos() {
        FotoArmazenamento a = armazenamento();
        assertThat(a.abrir("../segredo.txt")).isEmpty();
        assertThat(a.abrir("/etc/passwd")).isEmpty();
        assertThat(a.abrir("fotos/../../x")).isEmpty();
    }
}
