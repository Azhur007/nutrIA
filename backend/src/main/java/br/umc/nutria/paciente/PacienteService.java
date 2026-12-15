package br.umc.nutria.paciente;

import br.umc.nutria.comum.ApiException;
import br.umc.nutria.paciente.PacienteDtos.HomeView;
import br.umc.nutria.paciente.PacienteDtos.NutricionistaView;
import br.umc.nutria.paciente.PacienteDtos.PerfilRequest;
import br.umc.nutria.paciente.PacienteDtos.PerfilView;
import br.umc.nutria.paciente.PacienteDtos.PrimeirosPassosRequest;
import br.umc.nutria.paciente.PacienteRepository.PacienteDados;
import br.umc.nutria.plano.PlanoDtos.PlanoView;
import br.umc.nutria.plano.PlanoService;
import br.umc.nutria.registro.RegistroService;
import br.umc.nutria.registro.RegistroService.EvolucaoView;
import br.umc.nutria.registro.RegistroService.RegistroView;
import br.umc.nutria.usuario.UsuarioRepository;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PacienteService {

    private final PacienteRepository pacientes;
    private final UsuarioRepository usuarios;
    private final PlanoService planos;
    private final RegistroService registros;

    public PacienteService(PacienteRepository pacientes, UsuarioRepository usuarios, PlanoService planos,
                           RegistroService registros) {
        this.pacientes = pacientes;
        this.usuarios = usuarios;
        this.planos = planos;
        this.registros = registros;
    }

    @Transactional(readOnly = true)
    public HomeView home(int pacienteId) {
        PacienteDados p = dados(pacienteId);
        EvolucaoView evolucao = registros.evolucao(pacienteId);
        Optional<PlanoView> plano = planoVisivel(pacienteId);
        List<RegistroView> lista = evolucao.registros();
        LocalDate ultimo = lista.isEmpty() ? null : lista.get(lista.size() - 1).data();
        return new HomeView(primeiroNome(p.nome()), p.peso(),
                evolucao.variacao() == null ? null : evolucao.variacao().peso(),
                plano.map(PlanoView::caloriaDiaria).orElse(null),
                plano.map(v -> v.refeicoes().size()).orElse(0),
                plano.isPresent(), ultimo, evolucao.registroDoMesEnviado(), onboardingCompleto(p), lista,
                plano.orElse(null));
    }

    @Transactional(readOnly = true)
    public Optional<PlanoView> planoVisivel(int pacienteId) {
        return planos.montar(pacienteId).filter(PlanoView::aprovado);
    }

    @Transactional(readOnly = true)
    public PerfilView perfil(int pacienteId) {
        PacienteDados p = dados(pacienteId);
        return new PerfilView(p.id(), p.nome(), p.email(), p.telefone(),
                br.umc.nutria.profissional.ProfissionalService.mascararCpfPublico(p.cpf()), p.dataNasc(), p.altura(),
                p.peso(), p.objetivo(), p.rotina(), p.restricaoAlimentar(), p.comandoVoz(), p.dataConsentimento(),
                onboardingCompleto(p));
    }

    @Transactional
    public PerfilView atualizarPerfil(int pacienteId, PerfilRequest dados) {
        PacienteDados p = dados(pacienteId);
        usuarios.atualizarDados(pacienteId, dados.nome().trim().replaceAll("\\s+", " "), dados.telefone(),
                dados.comandoVoz());
        pacientes.atualizarDadosClinicos(pacienteId, p.dataNasc(), p.altura(), p.peso(), opcional(dados.objetivo()),
                opcional(dados.rotina()), opcional(dados.restricaoAlimentar()));
        return perfil(pacienteId);
    }

    @Transactional
    public PerfilView primeirosPassos(int pacienteId, PrimeirosPassosRequest dados) {
        dados(pacienteId);
        if (dados.dataNasc().isBefore(LocalDate.now().minusYears(120))) {
            throw ApiException.invalido("Data de nascimento inválida.");
        }
        pacientes.atualizarDadosClinicos(pacienteId, dados.dataNasc(), dados.altura(), dados.peso(),
                opcional(dados.objetivo()), opcional(dados.rotina()), opcional(dados.restricaoAlimentar()));
        return perfil(pacienteId);
    }

    @Transactional(readOnly = true)
    public NutricionistaView nutricionista(int pacienteId) {
        PacienteDados p = dados(pacienteId);
        PacienteRepository.Nutricionista n = pacientes.nutricionistaDe(pacienteId)
                .orElseThrow(() -> ApiException.naoEncontrado("Você ainda não tem um nutricionista vinculado."));
        EvolucaoView evolucao = registros.evolucao(pacienteId);
        Optional<PlanoView> plano = planoVisivel(pacienteId);
        List<RegistroView> lista = evolucao.registros();
        return new NutricionistaView(n.nome(), n.crnRegional() + " " + n.crnNumero(), n.email(), n.telefone(),
                plano.isPresent(), plano.map(PlanoView::dataAprovacao).orElse(null), p.restricaoAlimentar(),
                lista.isEmpty() ? null : lista.get(lista.size() - 1).data(), evolucao.composicaoAtual());
    }

    private PacienteDados dados(int pacienteId) {
        return pacientes.buscar(pacienteId)
                .orElseThrow(() -> ApiException.naoEncontrado("Cadastro de paciente não encontrado."));
    }

    static boolean onboardingCompleto(PacienteDados p) {
        return p.dataNasc() != null && p.altura() != null && p.peso() != null && p.objetivo() != null;
    }

    static String opcional(String texto) {
        return texto == null || texto.isBlank() ? null : texto.trim();
    }

    static String primeiroNome(String nome) {
        String limpo = nome.trim();
        int espaco = limpo.indexOf(' ');
        return espaco > 0 ? limpo.substring(0, espaco) : limpo;
    }
}
