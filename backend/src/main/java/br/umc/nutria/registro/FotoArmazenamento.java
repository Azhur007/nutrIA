package br.umc.nutria.registro;

import br.umc.nutria.comum.ApiException;
import br.umc.nutria.config.NutriaProperties;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.Iterator;
import java.util.Optional;
import java.util.UUID;
import javax.imageio.ImageIO;
import javax.imageio.ImageReadParam;
import javax.imageio.ImageReader;
import javax.imageio.stream.ImageInputStream;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

/**
 * Guarda as fotos fora da pasta pública, com nome aleatório. Cada imagem é validada pelo conteúdo
 * (assinatura JPEG/PNG), tem as dimensões conferidas antes da decodificação e é regravada em JPEG,
 * o que descarta metadados (EXIF, localização) e qualquer conteúdo embutido. A decodificação já reduz
 * a imagem para no máximo 1600 px de lado, limitando o uso de memória.
 */
@Component
public class FotoArmazenamento {

    static final long TAMANHO_MAXIMO = 10L * 1024 * 1024;
    private static final int LADO_MINIMO = 200;
    private static final int LADO_MAXIMO = 6000;
    private static final int LADO_GRAVADO = 1600;
    private static final String PASTA = "fotos";

    private final Path base;

    public FotoArmazenamento(NutriaProperties propriedades) {
        this.base = Path.of(propriedades.storageDir()).toAbsolutePath().normalize();
        try {
            Files.createDirectories(base.resolve(PASTA));
        } catch (IOException e) {
            throw new UncheckedIOException("Não foi possível preparar a pasta de fotos", e);
        }
    }

    public String salvar(MultipartFile arquivo, String posicao) {
        return gravar(validar(arquivo, posicao), posicao);
    }

    public BufferedImage validar(MultipartFile arquivo, String posicao) {
        if (arquivo == null || arquivo.isEmpty()) {
            throw ApiException.invalido("Envie a foto " + posicao + ".");
        }
        if (arquivo.getSize() > TAMANHO_MAXIMO) {
            throw new ApiException(org.springframework.http.HttpStatus.valueOf(413),
                    "Cada foto deve ter no máximo 10 MB.");
        }
        byte[] conteudo;
        try {
            conteudo = arquivo.getBytes();
        } catch (IOException e) {
            throw ApiException.invalido("Não foi possível ler a foto " + posicao + ".");
        }
        if (!jpeg(conteudo) && !png(conteudo)) {
            throw ApiException.invalido("A foto " + posicao + " deve estar em JPG ou PNG.");
        }
        return decodificar(conteudo, posicao);
    }

    public String gravar(BufferedImage imagem, String posicao) {
        if (!posicao.matches("^(frente|lateral|costas)$")) {
            throw ApiException.invalido("Posição de foto inválida.");
        }
        String nome = UUID.randomUUID() + "_" + posicao + ".jpg";
        Path destino = resolver(PASTA + "/" + nome)
                .orElseThrow(() -> ApiException.invalido("Nome de arquivo inválido."));
        try (OutputStream saida = Files.newOutputStream(destino, StandardOpenOption.CREATE_NEW, StandardOpenOption.WRITE)) {
            if (!ImageIO.write(imagem, "jpg", saida)) {
                throw new IOException("Codificador JPEG indisponível");
            }
        } catch (IOException e) {
            remover(PASTA + "/" + nome);
            throw new UncheckedIOException("Falha ao gravar a foto", e);
        }
        return PASTA + "/" + nome;
    }

    public Optional<Resource> abrir(String caminho) {
        return resolver(caminho)
                .filter(Files::isRegularFile)
                .map(FileSystemResource::new);
    }

    public void remover(String caminho) {
        resolver(caminho).ifPresent(p -> {
            try {
                Files.deleteIfExists(p);
            } catch (IOException ignorada) {
                // arquivo já removido ou inacessível: nada a fazer
            }
        });
    }

    public static String posicao(String caminho) {
        if (caminho == null) {
            return "foto";
        }
        if (caminho.endsWith("_frente.jpg")) {
            return "frente";
        }
        if (caminho.endsWith("_lateral.jpg")) {
            return "lateral";
        }
        if (caminho.endsWith("_costas.jpg")) {
            return "costas";
        }
        return "foto";
    }

    private Optional<Path> resolver(String caminho) {
        if (caminho == null || caminho.contains("..") || caminho.contains("\\") || caminho.startsWith("/")) {
            return Optional.empty();
        }
        Path alvo = base.resolve(caminho).normalize();
        return alvo.startsWith(base.resolve(PASTA)) ? Optional.of(alvo) : Optional.empty();
    }

    private static BufferedImage decodificar(byte[] conteudo, String posicao) {
        try (ImageInputStream entrada = ImageIO.createImageInputStream(new ByteArrayInputStream(conteudo))) {
            Iterator<ImageReader> leitores = ImageIO.getImageReaders(entrada);
            if (!leitores.hasNext()) {
                throw ApiException.invalido("A foto " + posicao + " não é uma imagem válida.");
            }
            ImageReader leitor = leitores.next();
            try {
                leitor.setInput(entrada, true, true);
                int largura = leitor.getWidth(0);
                int altura = leitor.getHeight(0);
                if (largura < LADO_MINIMO || altura < LADO_MINIMO || largura > LADO_MAXIMO || altura > LADO_MAXIMO) {
                    throw ApiException.invalido("A foto " + posicao + " deve ter entre 200 e 6000 pixels de lado.");
                }
                int fator = Math.max(1, (int) Math.ceil(Math.max(largura, altura) / (double) LADO_GRAVADO));
                ImageReadParam parametros = leitor.getDefaultReadParam();
                parametros.setSourceSubsampling(fator, fator, 0, 0);
                BufferedImage original = leitor.read(0, parametros);
                BufferedImage rgb = new BufferedImage(original.getWidth(), original.getHeight(), BufferedImage.TYPE_INT_RGB);
                Graphics2D g = rgb.createGraphics();
                try {
                    g.drawImage(original, 0, 0, java.awt.Color.WHITE, null);
                } finally {
                    g.dispose();
                }
                return rgb;
            } finally {
                leitor.dispose();
            }
        } catch (IOException | RuntimeException e) {
            if (e instanceof ApiException api) {
                throw api;
            }
            throw ApiException.invalido("A foto " + posicao + " não é uma imagem válida.");
        }
    }

    private static boolean jpeg(byte[] b) {
        return b.length > 3 && (b[0] & 0xFF) == 0xFF && (b[1] & 0xFF) == 0xD8 && (b[2] & 0xFF) == 0xFF;
    }

    private static boolean png(byte[] b) {
        byte[] assinatura = {(byte) 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A};
        if (b.length < assinatura.length) {
            return false;
        }
        for (int i = 0; i < assinatura.length; i++) {
            if (b[i] != assinatura[i]) {
                return false;
            }
        }
        return true;
    }
}
