package br.umc.nutria.auth;

import org.springframework.security.core.session.SessionInformation;
import org.springframework.security.core.session.SessionRegistry;
import org.springframework.stereotype.Component;

@Component
public class SessoesAtivas {

    private final SessionRegistry registro;

    public SessoesAtivas(SessionRegistry registro) {
        this.registro = registro;
    }

    public void registrar(String idSessao, UsuarioAutenticado usuario) {
        registro.registerNewSession(idSessao, usuario);
    }

    public void encerrarTodas(int usuarioId) {
        encerrarOutras(usuarioId, null);
    }

    public void encerrarOutras(int usuarioId, String idSessaoMantida) {
        for (Object principal : registro.getAllPrincipals()) {
            if (principal instanceof UsuarioAutenticado u && u.id() == usuarioId) {
                for (SessionInformation sessao : registro.getAllSessions(principal, false)) {
                    if (!sessao.getSessionId().equals(idSessaoMantida)) {
                        sessao.expireNow();
                    }
                }
            }
        }
    }
}
