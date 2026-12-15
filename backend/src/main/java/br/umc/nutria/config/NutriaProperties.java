package br.umc.nutria.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "nutria")
public record NutriaProperties(
        String frontendUrl,
        String storageDir,
        boolean cookieSecure,
        Mail mail,
        Ia ia) {

    public record Mail(String modo, String remetente) {
    }

    public record Ia(String url, String chave) {
    }
}
