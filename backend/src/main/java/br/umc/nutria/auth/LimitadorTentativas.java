package br.umc.nutria.auth;

import java.time.Duration;
import java.time.Instant;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class LimitadorTentativas {

    private static final int LIMITE_CHAVES = 100_000;

    private record Janela(int contagem, Instant inicio) {
    }

    private final ConcurrentHashMap<String, Janela> janelas = new ConcurrentHashMap<>();

    public boolean excedeu(String chave, int maximo, Duration duracao) {
        Janela j = janelas.get(chave);
        return j != null && !expirou(j, duracao) && j.contagem() >= maximo;
    }

    public void registrar(String chave, Duration duracao) {
        if (janelas.size() >= LIMITE_CHAVES) {
            limparExpiradas(duracao);
        }
        Instant agora = Instant.now();
        janelas.compute(chave, (k, atual) -> (atual == null || expirou(atual, duracao))
                ? new Janela(1, agora)
                : new Janela(atual.contagem() + 1, atual.inicio()));
    }

    public void limpar(String chave) {
        janelas.remove(chave);
    }

    @Scheduled(fixedDelay = 600_000)
    void limpezaPeriodica() {
        limparExpiradas(Duration.ofHours(1));
    }

    private void limparExpiradas(Duration duracao) {
        janelas.entrySet().removeIf(e -> expirou(e.getValue(), duracao));
    }

    private static boolean expirou(Janela j, Duration duracao) {
        return j.inicio().plus(duracao).isBefore(Instant.now());
    }
}
