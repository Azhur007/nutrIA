package br.umc.nutria.usuario;

public record Usuario(
        int id,
        String nome,
        String email,
        String senhaHash,
        String telefone,
        Perfil perfil,
        boolean comandoVoz,
        boolean ativo) {
}
