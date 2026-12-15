package br.umc.nutria.email;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Profile;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;

/**
 * Usado apenas no perfil "dev": em vez de enviar o e-mail, escreve o conteúdo no log
 * para que o link de primeiro acesso ou de recuperação possa ser testado localmente.
 */
@Component
@Profile("dev")
@ConditionalOnProperty(prefix = "nutria.mail", name = "modo", havingValue = "log")
public class EnvioEmailLog implements EnvioEmail {

    private static final Logger log = LoggerFactory.getLogger(EnvioEmailLog.class);

    @Async
    @Override
    public void enviar(String para, String assunto, String texto) {
        log.info("[DEV] E-mail para {} | {}\n{}", para, assunto, texto);
    }
}
