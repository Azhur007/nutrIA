package br.umc.nutria.auth;

import br.umc.nutria.auth.AuthDtos.TokenResponse;
import br.umc.nutria.auth.AuthDtos.UsuarioResponse;
import br.umc.nutria.comum.ApiException;
import br.umc.nutria.comum.Transacoes;
import br.umc.nutria.config.NutriaProperties;
import br.umc.nutria.email.EnvioEmail;
import br.umc.nutria.paciente.PacienteRepository;
import br.umc.nutria.usuario.Perfil;
import br.umc.nutria.usuario.Usuario;
import br.umc.nutria.usuario.UsuarioRepository;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.time.Duration;
import java.util.Base64;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {

    private static final SecureRandom ALEATORIO = new SecureRandom();

    private static final String HASH_FICTICIO =
            "$2a$12$9a3tbVYRQEUmh/tN2dY9VOV1mP2O4ptGjGUgWyfyXnkqtmEDY/ZXy";
    private static final Duration JANELA = Duration.ofMinutes(15);
    private static final String CREDENCIAIS_INVALIDAS = "E-mail ou senha inválidos.";

    private final UsuarioRepository usuarios;
    private final PacienteRepository pacientes;
    private final TokenRepository tokens;
    private final PasswordEncoder encoder;
    private final LimitadorTentativas limitador;
    private final SessoesAtivas sessoes;
    private final EnvioEmail email;
    private final NutriaProperties propriedades;

    public AuthService(UsuarioRepository usuarios, PacienteRepository pacientes, TokenRepository tokens,
                       PasswordEncoder encoder, LimitadorTentativas limitador, SessoesAtivas sessoes,
                       EnvioEmail email, NutriaProperties propriedades) {
        this.usuarios = usuarios;
        this.pacientes = pacientes;
        this.tokens = tokens;
        this.encoder = encoder;
        this.limitador = limitador;
        this.sessoes = sessoes;
        this.email = email;
        this.propriedades = propriedades;
    }

    public static String normalizarEmail(String email) {
        return email == null ? "" : email.trim().toLowerCase(Locale.ROOT);
    }

    public UsuarioAutenticado autenticar(String emailInformado, String senha, String perfilInformado, String ip) {
        String emailNormalizado = normalizarEmail(emailInformado);
        String chaveIp = "login-ip:" + ip;
        String chaveEmail = "login-email:" + emailNormalizado;
        if (limitador.excedeu(chaveIp, 20, JANELA) || limitador.excedeu(chaveEmail, 5, JANELA)) {
            throw new ApiException(HttpStatus.TOO_MANY_REQUESTS,
                    "Muitas tentativas de acesso. Aguarde alguns minutos e tente novamente.");
        }
        Optional<Usuario> encontrado = usuarios.buscarPorEmail(emailNormalizado);
        String hash = encontrado.map(Usuario::senhaHash).orElse(HASH_FICTICIO);
        boolean senhaConfere = confere(senha, hash);
        boolean perfilConfere = perfilInformado == null || perfilInformado.isBlank()
                || encontrado.map(u -> u.perfil().valorBanco().equals(perfilInformado)).orElse(false);
        if (encontrado.isEmpty() || !senhaConfere || !perfilConfere || !encontrado.get().ativo()) {
            limitador.registrar(chaveIp, JANELA);
            limitador.registrar(chaveEmail, JANELA);
            throw new ApiException(HttpStatus.UNAUTHORIZED, CREDENCIAIS_INVALIDAS);
        }
        limitador.limpar(chaveEmail);
        Usuario u = encontrado.get();
        return new UsuarioAutenticado(u.id(), u.nome(), u.email(), u.perfil());
    }

    public UsuarioResponse dados(int usuarioId) {
        Usuario u = usuarios.buscarPorId(usuarioId)
                .filter(Usuario::ativo)
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "Faça login para continuar."));
        return new UsuarioResponse(u.id(), u.nome(), u.email(), u.perfil().valorBanco(), u.comandoVoz());
    }

    @Transactional
    public void solicitarRecuperacao(String emailInformado, String ip) {
        String emailNormalizado = normalizarEmail(emailInformado);
        String chaveIp = "rec-ip:" + ip;
        String chaveEmail = "rec-email:" + emailNormalizado;
        if (limitador.excedeu(chaveIp, 10, Duration.ofHours(1)) || limitador.excedeu(chaveEmail, 3, Duration.ofHours(1))) {
            return;
        }
        limitador.registrar(chaveIp, Duration.ofHours(1));
        limitador.registrar(chaveEmail, Duration.ofHours(1));
        usuarios.buscarPorEmail(emailNormalizado)
                .filter(Usuario::ativo)
                .ifPresent(u -> {
                    UUID codigo = tokens.criar(u.id());
                    Transacoes.aposCommit(() -> email.enviar(u.email(), "nutrIA - recuperação de acesso",
                            "Olá, " + u.nome() + ".\n\nRecebemos um pedido para redefinir a sua senha. "
                                    + "Use o link abaixo (válido por até 48 horas e uma única vez):\n\n"
                                    + link(codigo) + "\n\nSe você não fez esse pedido, ignore esta mensagem."));
                });
    }

    @Transactional
    public void enviarConvite(int usuarioId, String nome, String destino) {
        UUID codigo = tokens.criar(usuarioId);
        Transacoes.aposCommit(() -> email.enviar(destino, "nutrIA - seu primeiro acesso",
                "Olá, " + nome + ".\n\nSeu cadastro na nutrIA foi criado. Para definir a sua senha e ler o termo "
                        + "de consentimento, acesse o link abaixo (válido por até 48 horas e uma única vez):\n\n"
                        + link(codigo) + "\n"));
    }

    public TokenResponse consultarToken(String codigo) {
        TokenRepository.InfoToken info = converter(codigo)
                .flatMap(tokens::consultar)
                .orElseThrow(() -> ApiException.naoEncontrado("Link inválido ou expirado. Solicite um novo."));
        return new TokenResponse(primeiroNome(info.nome()), info.perfil(), info.precisaConsentimento());
    }

    @Transactional
    public void definirSenha(String codigo, String novaSenha, boolean aceiteTermo) {
        UUID uuid = converter(codigo)
                .orElseThrow(() -> ApiException.naoEncontrado("Link inválido ou expirado. Solicite um novo."));
        TokenRepository.InfoToken info = tokens.consultar(uuid)
                .orElseThrow(() -> ApiException.naoEncontrado("Link inválido ou expirado. Solicite um novo."));
        Usuario usuario = usuarios.buscarPorId(info.usuarioId())
                .orElseThrow(() -> ApiException.naoEncontrado("Link inválido ou expirado. Solicite um novo."));
        SenhaPolitica.validar(novaSenha, usuario.email());
        if (info.precisaConsentimento() && !aceiteTermo) {
            throw ApiException.invalido("Para continuar, leia e aceite o termo de consentimento.");
        }
        int usuarioId = tokens.consumir(uuid)
                .orElseThrow(() -> ApiException.naoEncontrado("Link inválido ou expirado. Solicite um novo."));
        usuarios.atualizarSenha(usuarioId, encoder.encode(novaSenha));
        if (usuario.perfil() == Perfil.PACIENTE && aceiteTermo) {
            pacientes.registrarConsentimento(usuarioId);
        }
        sessoes.encerrarTodas(usuarioId);
    }

    @Transactional
    public void alterarSenha(int usuarioId, String senhaAtual, String novaSenha, String idSessaoAtual) {
        Usuario usuario = usuarios.buscarPorId(usuarioId)
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "Faça login para continuar."));
        String chave = "troca-senha:" + usuarioId;
        if (limitador.excedeu(chave, 5, JANELA)) {
            throw new ApiException(HttpStatus.TOO_MANY_REQUESTS, "Muitas tentativas. Aguarde alguns minutos.");
        }
        if (!confere(senhaAtual, usuario.senhaHash())) {
            limitador.registrar(chave, JANELA);
            throw ApiException.invalido("A senha atual não confere.");
        }
        if (senhaAtual.equals(novaSenha)) {
            throw ApiException.invalido("A nova senha deve ser diferente da atual.");
        }
        SenhaPolitica.validar(novaSenha, usuario.email());
        usuarios.atualizarSenha(usuarioId, encoder.encode(novaSenha));
        limitador.limpar(chave);
        sessoes.encerrarOutras(usuarioId, idSessaoAtual);
    }

    public String senhaInutilizavel() {
        byte[] aleatorio = new byte[32];
        ALEATORIO.nextBytes(aleatorio);
        return encoder.encode(Base64.getUrlEncoder().withoutPadding().encodeToString(aleatorio));
    }

    private boolean confere(String senha, String hash) {
        if (senha == null || senha.getBytes(StandardCharsets.UTF_8).length > 72) {
            encoder.matches("senha-invalida", HASH_FICTICIO);
            return false;
        }
        return encoder.matches(senha, hash);
    }

    private String link(UUID codigo) {
        return propriedades.frontendUrl() + "/definir-senha?token=" + codigo;
    }

    private static Optional<UUID> converter(String codigo) {
        if (codigo == null || !codigo.matches("^[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}$")) {
            return Optional.empty();
        }
        return Optional.of(UUID.fromString(codigo));
    }

    private static String primeiroNome(String nome) {
        String limpo = nome == null ? "" : nome.trim();
        int espaco = limpo.indexOf(' ');
        return espaco > 0 ? limpo.substring(0, espaco) : limpo;
    }
}
