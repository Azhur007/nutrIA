package br.umc.nutria.plano;

import br.umc.nutria.alimento.AlimentoRepository;
import br.umc.nutria.comum.ApiException;
import br.umc.nutria.consulta.ConsultaRepository;
import br.umc.nutria.plano.PlanoDtos.ItemRequest;
import br.umc.nutria.plano.PlanoDtos.ItemView;
import br.umc.nutria.plano.PlanoDtos.PlanoRequest;
import br.umc.nutria.plano.PlanoDtos.PlanoView;
import br.umc.nutria.plano.PlanoDtos.RefeicaoRequest;
import br.umc.nutria.plano.PlanoDtos.RefeicaoView;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PlanoService {

    private final PlanoRepository planos;
    private final AlimentoRepository alimentos;
    private final ConsultaRepository consultas;

    public PlanoService(PlanoRepository planos, AlimentoRepository alimentos, ConsultaRepository consultas) {
        this.planos = planos;
        this.alimentos = alimentos;
        this.consultas = consultas;
    }

    @Transactional(readOnly = true)
    public Optional<PlanoView> montar(int pacienteId) {
        return planos.buscarAtivo(pacienteId).map(plano -> {
            Map<Integer, List<ItemView>> itensPorRefeicao = planos.itens(plano.id()).stream()
                    .collect(Collectors.groupingBy(PlanoRepository.Item::refeicaoId,
                            Collectors.mapping(i -> new ItemView(i.alimentoId(), i.alimento(), i.caloriaPorcao()),
                                    Collectors.toList())));
            List<RefeicaoView> refeicoes = new ArrayList<>();
            BigDecimal total = BigDecimal.ZERO;
            int ordem = 1;
            for (PlanoRepository.Refeicao r : planos.refeicoes(plano.id())) {
                List<ItemView> itens = itensPorRefeicao.getOrDefault(r.id(), List.of());
                BigDecimal soma = itens.stream().map(ItemView::caloriaPorcao).reduce(BigDecimal.ZERO, BigDecimal::add);
                total = total.add(soma);
                refeicoes.add(new RefeicaoView(r.id(), ordem++, r.horario(), soma, itens));
            }
            return new PlanoView(plano.id(), plano.caloriaDiaria(), plano.obsProfissional(), plano.aprovado(),
                    plano.dataAprovacao(), plano.dataCriacao(), total, refeicoes);
        });
    }

    @Transactional
    public PlanoView salvar(int pacienteId, PlanoRequest dados) {
        Set<LocalTime> horarios = new HashSet<>();
        Map<String, String> nomes = new LinkedHashMap<>();
        for (RefeicaoRequest refeicao : dados.refeicoes()) {
            LocalTime horario = refeicao.horario().truncatedTo(ChronoUnit.MINUTES);
            if (!horarios.add(horario)) {
                throw ApiException.invalido("Duas refeições não podem ter o mesmo horário.");
            }
            Set<String> daRefeicao = new HashSet<>();
            for (ItemRequest item : refeicao.itens()) {
                String nome = PlanoDtos.normalizarNome(item.alimento());
                if (nome.isEmpty()) {
                    throw ApiException.invalido("Informe o nome de todos os alimentos.");
                }
                String chave = nome.toLowerCase(Locale.ROOT);
                if (!daRefeicao.add(chave)) {
                    throw ApiException.invalido("O alimento \"" + nome + "\" aparece repetido na refeição das " + horario + ".");
                }
                nomes.putIfAbsent(chave, nome);
            }
        }
        Map<String, Integer> ids = new HashMap<>();
        nomes.entrySet().stream().sorted(Map.Entry.comparingByKey())
                .forEach(e -> ids.put(e.getKey(), alimentos.obterOuCriar(e.getValue())));
        String observacao = dados.obsProfissional() == null ? null : dados.obsProfissional().trim();
        int planoId = planos.salvar(pacienteId, dados.caloriaDiaria(), observacao);
        planos.desativarRefeicoes(planoId);
        for (RefeicaoRequest refeicao : dados.refeicoes()) {
            int refeicaoId = planos.inserirRefeicao(planoId, refeicao.horario().truncatedTo(ChronoUnit.MINUTES));
            for (ItemRequest item : refeicao.itens()) {
                int alimentoId = ids.get(PlanoDtos.normalizarNome(item.alimento()).toLowerCase(Locale.ROOT));
                planos.inserirItem(refeicaoId, alimentoId, item.caloriaPorcao());
            }
        }
        return montar(pacienteId).orElseThrow();
    }

    /**
     * Mesma regra da transação do banco: o plano só é aprovado se as calorias cadastradas não
     * ultrapassarem a meta diária, e a aprovação fica registrada no plano e na consulta ao mesmo tempo.
     * Qualquer falha desfaz as duas alterações (rollback).
     */
    @Transactional
    public PlanoView aprovar(int pacienteId, int profissionalId, String observacao) {
        PlanoRepository.Plano plano = planos.buscarAtivo(pacienteId)
                .orElseThrow(() -> ApiException.naoEncontrado("Este paciente ainda não tem plano alimentar."));
        BigDecimal meta = planos.travarParaAprovacao(plano.id())
                .orElseThrow(() -> ApiException.naoEncontrado("Este paciente ainda não tem plano alimentar."));
        if (plano.aprovado()) {
            throw ApiException.conflito("Este plano já está aprovado.");
        }
        if (planos.refeicoes(plano.id()).isEmpty()) {
            throw ApiException.invalido("Adicione ao menos uma refeição antes de aprovar o plano.");
        }
        BigDecimal total = planos.totalCalorias(plano.id());
        if (total.compareTo(BigDecimal.ZERO) <= 0) {
            throw ApiException.invalido("Adicione alimentos às refeições antes de aprovar o plano.");
        }
        if (total.compareTo(meta) > 0) {
            throw ApiException.invalido("As calorias do plano (" + total.toPlainString()
                    + " kcal) ultrapassam a meta diária (" + meta.toPlainString() + " kcal). Ajuste antes de aprovar.");
        }
        planos.aprovar(plano.id());
        String texto = "Plano alimentar aprovado";
        if (observacao != null && !observacao.isBlank()) {
            texto = texto + ". " + observacao.trim();
        }
        consultas.inserir(pacienteId, profissionalId, LocalDateTime.now().truncatedTo(ChronoUnit.SECONDS), texto);
        return montar(pacienteId).orElseThrow();
    }
}
