package br.umc.nutria.auth;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public final class AuthDtos {

    private AuthDtos() {
    }

    public record LoginRequest(
            @NotBlank(message = "Informe o e-mail.") @Size(max = 254) String email,
            @NotBlank(message = "Informe a senha.") @Size(max = 128) String senha,
            String perfil) {
    }

    public record RecuperarSenhaRequest(
            @NotBlank(message = "Informe o e-mail.") @Email(message = "E-mail inválido.") @Size(max = 254) String email) {
    }

    public record DefinirSenhaRequest(
            @NotBlank @Size(max = 64) String token,
            @NotBlank(message = "Informe a nova senha.") @Size(max = 128) String senha,
            boolean aceiteTermo) {
    }

    public record AlterarSenhaRequest(
            @NotBlank(message = "Informe a senha atual.") @Size(max = 128) String senhaAtual,
            @NotBlank(message = "Informe a nova senha.") @Size(max = 128) String novaSenha) {
    }

    public record UsuarioResponse(int id, String nome, String email, String perfil, boolean comandoVoz) {
    }

    public record TokenResponse(String nome, String perfil, boolean precisaConsentimento) {
    }

    public record MensagemResponse(String mensagem) {
    }

    public record CsrfResponse(String token) {
    }
}
