package br.umc.nutria.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.annotation.Profile;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

@Component
@Profile("dev")
class AvisoPerfilDev {

    private static final Logger log = LoggerFactory.getLogger(AvisoPerfilDev.class);

    @EventListener(ApplicationReadyEvent.class)
    void avisar() {
        log.warn("*** PERFIL DEV ATIVO: dados de demonstração carregados e links de e-mail exibidos no log. "
                + "Não use este perfil em produção. ***");
    }
}
