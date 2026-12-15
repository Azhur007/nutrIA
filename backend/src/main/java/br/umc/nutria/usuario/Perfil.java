package br.umc.nutria.usuario;

public enum Perfil {
    PROFISSIONAL("profissional"),
    PACIENTE("paciente");

    private final String valorBanco;

    Perfil(String valorBanco) {
        this.valorBanco = valorBanco;
    }

    public String valorBanco() {
        return valorBanco;
    }

    public static Perfil doBanco(String valor) {
        for (Perfil p : values()) {
            if (p.valorBanco.equals(valor)) {
                return p;
            }
        }
        throw new IllegalArgumentException("Perfil desconhecido");
    }
}
