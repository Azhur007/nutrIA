package br.umc.nutria.config;

import br.umc.nutria.comum.ErroResponse;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.core.session.SessionRegistry;
import org.springframework.security.core.session.SessionRegistryImpl;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.security.web.csrf.CookieCsrfTokenRepository;
import org.springframework.security.web.header.writers.ReferrerPolicyHeaderWriter;
import org.springframework.security.web.header.writers.StaticHeadersWriter;
import org.springframework.security.web.session.HttpSessionEventPublisher;

@Configuration
@EnableWebSecurity
public class SecurityConfig {

    @Bean
    PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder(12);
    }

    @Bean
    UserDetailsService semUsuariosEmMemoria() {
        return nome -> {
            throw new UsernameNotFoundException("Autenticação feita apenas pelo AuthService.");
        };
    }

    @Bean
    SecurityContextRepository securityContextRepository() {
        return new HttpSessionSecurityContextRepository();
    }

    @Bean
    SessionRegistry sessionRegistry() {
        return new SessionRegistryImpl();
    }

    @Bean
    HttpSessionEventPublisher httpSessionEventPublisher() {
        return new HttpSessionEventPublisher();
    }

    @Bean
    CookieCsrfTokenRepository csrfTokenRepository(NutriaProperties propriedades) {
        CookieCsrfTokenRepository repositorio = CookieCsrfTokenRepository.withHttpOnlyFalse();
        repositorio.setCookieCustomizer(cookie -> cookie
                .sameSite("Strict")
                .secure(propriedades.cookieSecure())
                .path("/"));
        return repositorio;
    }

    @Bean
    SecurityFilterChain securityFilterChain(HttpSecurity http,
                                            SecurityContextRepository contextRepository,
                                            SessionRegistry sessionRegistry,
                                            CookieCsrfTokenRepository csrfTokenRepository) throws Exception {
        http
                .securityContext(contexto -> contexto.securityContextRepository(contextRepository))
                .csrf(csrf -> csrf
                        .csrfTokenRepository(csrfTokenRepository)
                        .csrfTokenRequestHandler(new SpaCsrfTokenRequestHandler()))
                .cors(cors -> cors.disable())
                .httpBasic(basic -> basic.disable())
                .formLogin(form -> form.disable())
                .requestCache(cache -> cache.disable())
                .sessionManagement(sessao -> sessao
                        .sessionFixation(fixacao -> fixacao.changeSessionId())
                        .maximumSessions(5)
                        .sessionRegistry(sessionRegistry)
                        .expiredSessionStrategy(evento ->
                                escreverErro(evento.getResponse(), 401, "Sua sessão foi encerrada. Entre novamente.")))
                .authorizeHttpRequests(regras -> regras
                        .requestMatchers(HttpMethod.GET, "/actuator/health").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/auth/csrf", "/api/auth/token/*").permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/auth/login", "/api/auth/recuperar-senha",
                                "/api/auth/definir-senha").permitAll()
                        .requestMatchers("/api/profissional/**").hasRole("PROFISSIONAL")
                        .requestMatchers("/api/paciente/**").hasRole("PACIENTE")
                        .requestMatchers("/api/auth/**").authenticated()
                        .anyRequest().denyAll())
                .exceptionHandling(erros -> erros
                        .authenticationEntryPoint((req, res, ex) -> escreverErro(res, 401, "Faça login para continuar."))
                        .accessDeniedHandler((req, res, ex) -> escreverErro(res, 403, "Acesso negado.")))
                .logout(saida -> saida
                        .logoutUrl("/api/auth/logout")
                        .deleteCookies("NUTRIA_SESSION")
                        .invalidateHttpSession(true)
                        .clearAuthentication(true)
                        .logoutSuccessHandler((req, res, auth) -> res.setStatus(204)))
                .headers(cabecalhos -> cabecalhos
                        .contentSecurityPolicy(csp -> csp.policyDirectives(
                                "default-src 'none'; frame-ancestors 'none'; base-uri 'none'; form-action 'none'"))
                        .referrerPolicy(ref -> ref.policy(ReferrerPolicyHeaderWriter.ReferrerPolicy.NO_REFERRER))
                        .frameOptions(frame -> frame.deny())
                        .httpStrictTransportSecurity(hsts -> hsts.includeSubDomains(true).maxAgeInSeconds(31_536_000))
                        .addHeaderWriter(new StaticHeadersWriter("Permissions-Policy", "camera=(), microphone=(), geolocation=()")));
        return http.build();
    }

    static void escreverErro(HttpServletResponse resposta, int status, String mensagem) throws IOException {
        if (resposta.isCommitted()) {
            return;
        }
        resposta.setStatus(status);
        resposta.setCharacterEncoding(StandardCharsets.UTF_8.name());
        resposta.setContentType(MediaType.APPLICATION_JSON_VALUE);
        ErroResponse erro = ErroResponse.de(status, mensagem);
        resposta.getWriter().write("{\"status\":" + erro.status() + ",\"mensagem\":\"" + erro.mensagem() + "\",\"campos\":{}}");
    }
}
