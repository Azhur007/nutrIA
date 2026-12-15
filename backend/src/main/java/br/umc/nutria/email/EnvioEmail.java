package br.umc.nutria.email;

public interface EnvioEmail {

    void enviar(String para, String assunto, String texto);
}
