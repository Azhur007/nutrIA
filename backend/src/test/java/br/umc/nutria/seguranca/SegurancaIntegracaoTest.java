package br.umc.nutria.seguranca;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasItems;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import br.umc.nutria.auth.UsuarioAutenticado;
import br.umc.nutria.usuario.Perfil;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;

/**
 * Testes de ponta a ponta da API contra um PostgreSQL real com os dados de demonstração (perfil dev).
 * Requer o banco do docker-compose (ou o serviço do CI) com os papéis criados por infra/postgres/01-roles.sh.
 */
@SpringBootTest(properties = {"nutria.storage-dir=target/dados-teste", "nutria.ia.chave="})
@ActiveProfiles("dev")
@Transactional
class SegurancaIntegracaoTest {

    @Autowired
    WebApplicationContext contexto;

    @Autowired
    JdbcClient jdbc;

    MockMvc mvc;

    @BeforeEach
    void preparar() {
        mvc = MockMvcBuilders.webAppContextSetup(contexto).apply(springSecurity()).build();
    }

    private int id(String email) {
        return jdbc.sql("select id from usuario where email = :email").param("email", email).query(Integer.class).single();
    }

    private RequestPostProcessor como(String email, Perfil perfil) {
        UsuarioAutenticado u = new UsuarioAutenticado(id(email), "Teste", email, perfil);
        return authentication(UsernamePasswordAuthenticationToken.authenticated(u, null, u.autoridades()));
    }

    private RequestPostProcessor ana() {
        return como("ana.silva@nutria.com.br", Perfil.PROFISSIONAL);
    }

    private RequestPostProcessor mariana() {
        return como("mariana@email.com", Perfil.PACIENTE);
    }

    @Test
    void rotasProtegidasExigemLogin() throws Exception {
        mvc.perform(get("/api/paciente/home")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/profissional/painel")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/auth/me")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/qualquer-coisa")).andExpect(status().isUnauthorized());
    }

    @Test
    void loginSemTokenCsrfEhRecusado() throws Exception {
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"mariana@email.com\",\"senha\":\"Nutria@2026\"}"))
                .andExpect(status().isForbidden());
    }

    @Test
    void loginComSenhaErradaTemMensagemGenerica() throws Exception {
        mvc.perform(post("/api/auth/login").with(csrf()).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"mariana@email.com\",\"senha\":\"errada123\"}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.mensagem").value("E-mail ou senha inválidos."));
        mvc.perform(post("/api/auth/login").with(csrf()).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"naoexiste@email.com\",\"senha\":\"errada123\"}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.mensagem").value("E-mail ou senha inválidos."));
    }

    @Test
    void loginCorretoNaAreaErradaEhRecusado() throws Exception {
        mvc.perform(post("/api/auth/login").with(csrf()).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"mariana@email.com\",\"senha\":\"Nutria@2026\",\"perfil\":\"profissional\"}"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void loginCorretoCriaSessaoSemExporSenha() throws Exception {
        mvc.perform(post("/api/auth/login").with(csrf()).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"MARIANA@email.com\",\"senha\":\"Nutria@2026\",\"perfil\":\"paciente\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.perfil").value("paciente"))
                .andExpect(jsonPath("$.senha").doesNotExist());
    }

    @Test
    void forcaBrutaEhBloqueada() throws Exception {
        String corpo = "{\"email\":\"camila.rocha@email.com\",\"senha\":\"tentativa1\"}";
        for (int i = 0; i < 5; i++) {
            mvc.perform(post("/api/auth/login").with(csrf()).contentType(MediaType.APPLICATION_JSON).content(corpo))
                    .andExpect(status().isUnauthorized());
        }
        mvc.perform(post("/api/auth/login").with(csrf()).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"camila.rocha@email.com\",\"senha\":\"Nutria@2026\"}"))
                .andExpect(status().isTooManyRequests());
    }

    @Test
    void pacienteNaoAcessaAreaDoProfissional() throws Exception {
        mvc.perform(get("/api/profissional/pacientes").with(mariana())).andExpect(status().isForbidden());
        mvc.perform(get("/api/paciente/home").with(ana())).andExpect(status().isForbidden());
    }

    @Test
    void profissionalNaoAcessaPacienteDeOutroProfissional() throws Exception {
        int fernanda = id("fernanda.souza@email.com");
        mvc.perform(get("/api/profissional/pacientes/" + fernanda).with(ana())).andExpect(status().isNotFound());
        mvc.perform(post("/api/profissional/pacientes/" + fernanda + "/plano/aprovacao").with(ana()).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON).content("{\"revisado\":true}"))
                .andExpect(status().isNotFound());
        mvc.perform(get("/api/profissional/pacientes/" + fernanda + "/fotos/1").with(ana()))
                .andExpect(status().isNotFound());
    }

    @Test
    void respostaDetalheMascaraCpf() throws Exception {
        int mari = id("mariana@email.com");
        mvc.perform(get("/api/profissional/pacientes/" + mari).with(ana()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.cpf").value("***.018.159-**"))
                .andExpect(jsonPath("$.status").value("EM_ACOMPANHAMENTO"));
    }

    @Test
    void aprovacaoRespeitaMetaDeCaloriasEDesfazTudo() throws Exception {
        int lucas = id("lucas.pereira@email.com");
        int consultasAntes = jdbc.sql("select count(*) from consulta where id_paciente = :p").param("p", lucas)
                .query(Integer.class).single();
        mvc.perform(post("/api/profissional/pacientes/" + lucas + "/plano/aprovacao").with(ana()).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON).content("{\"revisado\":true}"))
                .andExpect(status().is(422))
                .andExpect(jsonPath("$.mensagem", containsString("ultrapassam a meta")));
        Boolean aprovado = jdbc.sql("select aprovacao from plano_alimentar where id_paciente = :p").param("p", lucas)
                .query(Boolean.class).single();
        int consultasDepois = jdbc.sql("select count(*) from consulta where id_paciente = :p").param("p", lucas)
                .query(Integer.class).single();
        org.assertj.core.api.Assertions.assertThat(aprovado).isFalse();
        org.assertj.core.api.Assertions.assertThat(consultasDepois).isEqualTo(consultasAntes);
    }

    @Test
    void cadastroDePacienteValidaCpfEDuplicidade() throws Exception {
        String base = "{\"nome\":\"Paula Nunes\",\"cpf\":\"%s\",\"dataNasc\":\"1990-02-10\",\"email\":\"%s\","
                + "\"telefone\":\"11912345678\",\"objetivo\":\"Emagrecimento\",\"peso\":70.5,\"altura\":1.66}";
        mvc.perform(post("/api/profissional/pacientes").with(ana()).with(csrf()).contentType(MediaType.APPLICATION_JSON)
                        .content(base.formatted("12345678900", "paula@email.com")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.campos.cpf").exists());
        mvc.perform(post("/api/profissional/pacientes").with(ana()).with(csrf()).contentType(MediaType.APPLICATION_JSON)
                        .content(base.formatted("25276018987", "MARIANA@email.com")))
                .andExpect(status().isConflict());
        mvc.perform(post("/api/profissional/pacientes").with(ana()).with(csrf()).contentType(MediaType.APPLICATION_JSON)
                        .content(base.formatted("25276018987", "paula@email.com")))
                .andExpect(status().isCreated());
    }

    @Test
    void injecaoSqlNaBuscaNaoTemEfeito() throws Exception {
        mvc.perform(get("/api/profissional/pacientes").param("busca", "' or 1=1 --").with(ana()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
        mvc.perform(get("/api/profissional/pacientes").param("busca", "%").with(ana()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void uploadRecusaArquivoQueNaoEImagem() throws Exception {
        MockMultipartFile falso = new MockMultipartFile("fotoFrente", "x.jpg", "image/jpeg", "<svg onload=alert(1)>".getBytes());
        MockMultipartFile lateral = new MockMultipartFile("fotoLateral", "y.jpg", "image/jpeg", "abc".getBytes());
        MockMultipartFile costas = new MockMultipartFile("fotoCostas", "z.jpg", "image/jpeg", "abc".getBytes());
        int beatriz = id("beatriz.santos@email.com");
        mvc.perform(multipart("/api/paciente/registros").file(falso).file(lateral).file(costas)
                        .param("altura", "1.60").param("peso", "55").param("tronco", "86").param("barriga", "68")
                        .param("anteBraco", "23").param("panturrilha", "34").param("coxa", "52").param("braco", "26")
                        .param("autorizacao", "true")
                        .with(como("beatriz.santos@email.com", Perfil.PACIENTE)).with(csrf()))
                .andExpect(status().is(422));
        int noMes = jdbc.sql("select count(*) from estimativa_comp_corporal where id_paciente = :p and dataa = current_date")
                .param("p", beatriz).query(Integer.class).single();
        org.assertj.core.api.Assertions.assertThat(noMes).isZero();
    }

    @Test
    void cabecalhosDeSegurancaPresentes() throws Exception {
        mvc.perform(get("/api/paciente/home").with(mariana()))
                .andExpect(status().isOk())
                .andExpect(header().string("X-Content-Type-Options", "nosniff"))
                .andExpect(header().string("X-Frame-Options", "DENY"))
                .andExpect(header().string("Content-Security-Policy", containsString("default-src 'none'")))
                .andExpect(header().string("Referrer-Policy", "no-referrer"))
                .andExpect(header().string("Cache-Control", containsString("no-store")));
    }

    @Test
    void pacienteSoVePlanoAprovado() throws Exception {
        mvc.perform(get("/api/paciente/plano").with(como("lucas.pereira@email.com", Perfil.PACIENTE)))
                .andExpect(status().isNotFound());
        mvc.perform(get("/api/paciente/plano").with(mariana()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.aprovado").value(true));
    }

    @Test
    void perfilDoPacienteNaoPermiteTrocarEmailOuCpf() throws Exception {
        mvc.perform(put("/api/paciente/perfil").with(mariana()).with(csrf()).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nome\":\"Mariana Oliveira\",\"telefone\":\"11991234567\",\"comandoVoz\":true,"
                                + "\"email\":\"invasor@email.com\",\"cpf\":\"25276018987\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("mariana@email.com"))
                .andExpect(jsonPath("$.cpf").value("***.018.159-**"));
    }

    private int contarAlimentos(String nome) {
        return jdbc.sql("select count(*) from alimento where lower(nome) = lower(:nome) and status_ativo_ou_nao = true")
                .param("nome", nome).query(Integer.class).single();
    }

    private String planoCom(String... itens) {
        StringBuilder lista = new StringBuilder();
        for (int i = 0; i < itens.length; i++) {
            if (i > 0) {
                lista.append(',');
            }
            lista.append("{\"alimento\":\"").append(itens[i]).append("\",\"caloriaPorcao\":100}");
        }
        return "{\"caloriaDiaria\":2000,\"refeicoes\":[{\"horario\":\"08:00\",\"itens\":[" + lista + "]}]}";
    }

    @Test
    void planoAceitaAlimentoDigitadoLivrementeSemDuplicar() throws Exception {
        int pacienteJoao = 6;
        assertEquals(0, contarAlimentos("Cuscuz nordestino"));
        int cafesAntes = contarAlimentos("Café sem açúcar");
        mvc.perform(put("/api/profissional/pacientes/" + pacienteJoao + "/plano").with(ana()).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON).content(planoCom("  Cuscuz   nordestino ", "café SEM açúcar")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.refeicoes[0].itens[*].alimento").value(hasItems("Cuscuz nordestino", "Café sem açúcar")));
        assertEquals(1, contarAlimentos("Cuscuz nordestino"));
        assertEquals(cafesAntes, contarAlimentos("Café sem açúcar"));
        mvc.perform(put("/api/profissional/pacientes/" + pacienteJoao + "/plano").with(ana()).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON).content(planoCom("CUSCUZ NORDESTINO")))
                .andExpect(status().isOk());
        assertEquals(1, contarAlimentos("Cuscuz nordestino"));
    }

    @Test
    void planoRecusaNomeDeAlimentoInvalidoOuRepetido() throws Exception {
        String url = "/api/profissional/pacientes/6/plano";
        for (String ruim : new String[] {"<script>alert(1)</script>", "   ", "---", "a".repeat(101)}) {
            mvc.perform(put(url).with(ana()).with(csrf()).contentType(MediaType.APPLICATION_JSON).content(planoCom(ruim)))
                    .andExpect(status().is4xxClientError());
        }
        mvc.perform(put(url).with(ana()).with(csrf()).contentType(MediaType.APPLICATION_JSON).content(planoCom("Arroz", "arroz")))
                .andExpect(status().is4xxClientError())
                .andExpect(jsonPath("$.mensagem").value(containsString("repetido")));
        assertEquals(0, contarAlimentos("<script>alert(1)</script>"));
    }

    @Test
    void planoDePacienteDeOutroProfissionalNaoCriaAlimento() throws Exception {
        mvc.perform(put("/api/profissional/pacientes/11/plano").with(ana()).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON).content(planoCom("Alimento intruso")))
                .andExpect(status().isNotFound());
        assertEquals(0, contarAlimentos("Alimento intruso"));
    }
}
