package br.umc.nutria.registro;

import br.umc.nutria.comum.ApiException;
import br.umc.nutria.comum.Transacoes;
import br.umc.nutria.ia.ComposicaoCorporalService;
import br.umc.nutria.ia.ComposicaoCorporalService.Composicao;
import br.umc.nutria.paciente.PacienteRepository;
import br.umc.nutria.registro.EstimativaRepository.Estimativa;
import br.umc.nutria.registro.EstimativaRepository.Medidas;
import java.awt.image.BufferedImage;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

@Service
public class RegistroService {

    private final EstimativaRepository estimativas;
    private final PacienteRepository pacientes;
    private final FotoArmazenamento armazenamento;
    private final ComposicaoCorporalService composicao;

    public RegistroService(EstimativaRepository estimativas, PacienteRepository pacientes,
                           FotoArmazenamento armazenamento, ComposicaoCorporalService composicao) {
        this.estimativas = estimativas;
        this.pacientes = pacientes;
        this.armazenamento = armazenamento;
        this.composicao = composicao;
    }

    public record FotoView(int id, String posicao) {
    }

    public record RegistroView(int id, LocalDate data, Medidas medidas, List<FotoView> fotos) {
    }

    public record Variacao(BigDecimal peso, BigDecimal barriga, BigDecimal tronco, BigDecimal braco, BigDecimal coxa) {
    }

    public record EvolucaoView(List<RegistroView> registros, Composicao composicaoAtual, Variacao variacao,
                               boolean registroDoMesEnviado) {
    }

    @Transactional(readOnly = true)
    public EvolucaoView evolucao(int pacienteId) {
        List<Estimativa> lista = estimativas.listar(pacienteId);
        Map<Integer, List<FotoView>> fotos = estimativas.fotos(pacienteId).stream()
                .collect(Collectors.groupingBy(EstimativaRepository.Foto::estimativaId, LinkedHashMap::new,
                        Collectors.mapping(f -> new FotoView(f.id(), FotoArmazenamento.posicao(f.caminho())),
                                Collectors.toList())));
        List<RegistroView> registros = new ArrayList<>();
        for (Estimativa e : lista) {
            registros.add(new RegistroView(e.id(), e.data(), e.medidas(), fotos.getOrDefault(e.id(), List.of())));
        }
        Composicao atual = null;
        Variacao variacao = null;
        if (!lista.isEmpty()) {
            Medidas primeira = lista.get(0).medidas();
            Medidas ultima = lista.get(lista.size() - 1).medidas();
            atual = composicao.estimar(ultima).orElse(null);
            variacao = new Variacao(
                    ultima.peso().subtract(primeira.peso()),
                    ultima.barriga().subtract(primeira.barriga()),
                    ultima.tronco().subtract(primeira.tronco()),
                    ultima.braco().subtract(primeira.braco()),
                    ultima.coxa().subtract(primeira.coxa()));
        }
        return new EvolucaoView(registros, atual, variacao, estimativas.existeNoMesAtual(pacienteId));
    }

    @Transactional
    public RegistroView registrar(int pacienteId, Medidas medidas, MultipartFile frente, MultipartFile lateral,
                                  MultipartFile costas, boolean autorizacao) {
        validar(medidas);
        boolean temFoto = presente(frente) || presente(lateral) || presente(costas);
        if (temFoto && !autorizacao) {
            throw ApiException.invalido("Autorize o uso das fotos para o acompanhamento antes de enviar.");
        }
        if (temFoto && !(presente(frente) && presente(lateral) && presente(costas))) {
            throw ApiException.invalido("Envie as três fotos: frente, lateral e costas.");
        }
        if (estimativas.existeNoMesAtual(pacienteId)) {
            throw ApiException.conflito("Você já enviou o registro deste mês. O próximo poderá ser enviado no mês que vem.");
        }
        String[] posicoes = {"frente", "lateral", "costas"};
        MultipartFile[] arquivos = {frente, lateral, costas};
        List<BufferedImage> imagens = new ArrayList<>();
        if (temFoto) {
            for (int i = 0; i < posicoes.length; i++) {
                imagens.add(armazenamento.validar(arquivos[i], posicoes[i]));
            }
        }
        int estimativaId = estimativas.inserir(pacienteId, medidas);
        pacientes.atualizarPeso(pacienteId, medidas.altura(), medidas.peso());
        List<FotoView> fotos = new ArrayList<>();
        if (temFoto) {
            List<String> gravadas = new ArrayList<>();
            Transacoes.aoDesfazer(() -> gravadas.forEach(armazenamento::remover));
            for (int i = 0; i < posicoes.length; i++) {
                String caminho = armazenamento.gravar(imagens.get(i), posicoes[i]);
                gravadas.add(caminho);
                estimativas.inserirFoto(estimativaId, caminho);
            }
            for (EstimativaRepository.Foto f : estimativas.fotos(pacienteId)) {
                if (f.estimativaId() == estimativaId) {
                    fotos.add(new FotoView(f.id(), FotoArmazenamento.posicao(f.caminho())));
                }
            }
        }
        return new RegistroView(estimativaId, LocalDate.now(), medidas, fotos);
    }

    public Resource foto(int pacienteId, int fotoId) {
        return estimativas.caminhoFoto(pacienteId, fotoId)
                .flatMap(armazenamento::abrir)
                .orElseThrow(() -> ApiException.naoEncontrado("Foto não encontrada."));
    }

    static void validar(Medidas m) {
        faixa(m.altura(), "0.50", "2.60", "A altura deve estar entre 0,50 e 2,60 m.");
        faixa(m.peso(), "20", "400", "O peso deve estar entre 20 e 400 kg.");
        faixa(m.tronco(), "20", "300", "O tronco deve estar entre 20 e 300 cm.");
        faixa(m.barriga(), "20", "300", "A barriga (cintura) deve estar entre 20 e 300 cm.");
        faixa(m.anteBraco(), "5", "100", "O antebraço deve estar entre 5 e 100 cm.");
        faixa(m.panturrilha(), "10", "150", "A panturrilha deve estar entre 10 e 150 cm.");
        faixa(m.coxa(), "10", "200", "A coxa deve estar entre 10 e 200 cm.");
        faixa(m.braco(), "5", "150", "O braço deve estar entre 5 e 150 cm.");
    }

    private static void faixa(BigDecimal valor, String minimo, String maximo, String mensagem) {
        if (valor == null || valor.stripTrailingZeros().scale() > 2 || valor.compareTo(new BigDecimal(minimo)) < 0
                || valor.compareTo(new BigDecimal(maximo)) > 0) {
            throw ApiException.invalido(mensagem);
        }
    }

    private static boolean presente(MultipartFile arquivo) {
        return arquivo != null && !arquivo.isEmpty();
    }
}
