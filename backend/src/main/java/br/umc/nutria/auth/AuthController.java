package br.umc.nutria.auth;

import br.umc.nutria.auth.AuthDtos.AlterarSenhaRequest;
import br.umc.nutria.auth.AuthDtos.CsrfResponse;
import br.umc.nutria.auth.AuthDtos.DefinirSenhaRequest;
import br.umc.nutria.auth.AuthDtos.LoginRequest;
import br.umc.nutria.auth.AuthDtos.MensagemResponse;
import br.umc.nutria.auth.AuthDtos.RecuperarSenhaRequest;
import br.umc.nutria.auth.AuthDtos.TokenResponse;
import br.umc.nutria.auth.AuthDtos.UsuarioResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.security.web.csrf.CookieCsrfTokenRepository;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService servico;
    private final SecurityContextRepository contextos;
    private final CookieCsrfTokenRepository csrfTokens;
    private final SessoesAtivas sessoes;

    public AuthController(AuthService servico, SecurityContextRepository contextos,
                          CookieCsrfTokenRepository csrfTokens, SessoesAtivas sessoes) {
        this.servico = servico;
        this.contextos = contextos;
        this.csrfTokens = csrfTokens;
        this.sessoes = sessoes;
    }

    @GetMapping("/csrf")
    public CsrfResponse csrf(CsrfToken token) {
        return new CsrfResponse(token.getToken());
    }

    @PostMapping("/login")
    public UsuarioResponse login(@Valid @RequestBody LoginRequest dados,
                                 HttpServletRequest requisicao, HttpServletResponse resposta) {
        UsuarioAutenticado usuario = servico.autenticar(dados.email(), dados.senha(), dados.perfil(),
                requisicao.getRemoteAddr());

        HttpSession anterior = requisicao.getSession(false);
        if (anterior != null) {
            anterior.invalidate();
        }
        HttpSession sessao = requisicao.getSession(true);

        SecurityContext contexto = SecurityContextHolder.createEmptyContext();
        contexto.setAuthentication(UsernamePasswordAuthenticationToken.authenticated(usuario, null, usuario.autoridades()));
        SecurityContextHolder.setContext(contexto);
        contextos.saveContext(contexto, requisicao, resposta);
        sessoes.registrar(sessao.getId(), usuario);

        csrfTokens.saveToken(null, requisicao, resposta);
        csrfTokens.saveToken(csrfTokens.generateToken(requisicao), requisicao, resposta);

        return servico.dados(usuario.id());
    }

    @GetMapping("/me")
    public UsuarioResponse me(@AuthenticationPrincipal UsuarioAutenticado usuario) {
        return servico.dados(usuario.id());
    }

    @PostMapping("/recuperar-senha")
    @ResponseStatus(HttpStatus.ACCEPTED)
    public MensagemResponse recuperarSenha(@Valid @RequestBody RecuperarSenhaRequest dados, HttpServletRequest requisicao) {
        servico.solicitarRecuperacao(dados.email(), requisicao.getRemoteAddr());
        return new MensagemResponse(
                "Se o e-mail estiver cadastrado, você receberá as instruções para recuperar o acesso.");
    }

    @GetMapping("/token/{codigo}")
    public TokenResponse token(@PathVariable String codigo) {
        return servico.consultarToken(codigo);
    }

    @PostMapping("/definir-senha")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void definirSenha(@Valid @RequestBody DefinirSenhaRequest dados) {
        servico.definirSenha(dados.token(), dados.senha(), dados.aceiteTermo());
    }

    @PostMapping("/alterar-senha")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void alterarSenha(@AuthenticationPrincipal UsuarioAutenticado usuario,
                             @Valid @RequestBody AlterarSenhaRequest dados, HttpServletRequest requisicao) {
        HttpSession sessao = requisicao.getSession(false);
        servico.alterarSenha(usuario.id(), dados.senhaAtual(), dados.novaSenha(), sessao == null ? null : sessao.getId());
    }
}
