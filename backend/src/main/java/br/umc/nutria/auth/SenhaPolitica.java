package br.umc.nutria.auth;

import br.umc.nutria.comum.ApiException;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.Set;

public final class SenhaPolitica {

    private static final Set<String> COMUNS = Set.of(
            "12345678", "123456789", "1234567890", "password", "password1", "senha123", "senha1234",
            "qwerty123", "abc12345", "nutria2026", "nutria123", "mudar123", "admin123", "11111111");

    private SenhaPolitica() {
    }

    public static void validar(String senha, String email) {
        if (senha == null || senha.length() < 8) {
            throw ApiException.invalido("A senha deve ter pelo menos 8 caracteres.");
        }
        if (senha.length() > 64 || senha.getBytes(StandardCharsets.UTF_8).length > 72) {
            throw ApiException.invalido("A senha deve ter no máximo 64 caracteres.");
        }
        boolean letra = senha.chars().anyMatch(Character::isLetter);
        boolean numero = senha.chars().anyMatch(Character::isDigit);
        if (!letra || !numero) {
            throw ApiException.invalido("A senha deve combinar letras e números.");
        }
        String minuscula = senha.toLowerCase(Locale.ROOT);
        if (COMUNS.contains(minuscula)) {
            throw ApiException.invalido("Essa senha é muito comum. Escolha outra.");
        }
        if (email != null) {
            String usuario = email.toLowerCase(Locale.ROOT).split("@")[0];
            if (usuario.length() >= 4 && minuscula.contains(usuario)) {
                throw ApiException.invalido("A senha não pode conter o seu e-mail.");
            }
        }
    }
}
