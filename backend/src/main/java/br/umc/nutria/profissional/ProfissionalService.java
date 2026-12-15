package br.umc.nutria.profissional;

import br.umc.nutria.auth.AuthService;
import br.umc.nutria.auth.SessoesAtivas;
import br.umc.nutria.comum.ApiException;
import br.umc.nutria.consulta.ConsultaRepository;
import br.umc.nutria.consulta.ConsultaRepository.Consulta;
import br.umc.nutria.paciente.PacienteRepository;
import br.umc.nutria.paciente.PacienteRepository.PacienteDados;
import br.umc.nutria.paciente.PacienteRepository.PacienteResumo;
import br.umc.nutria.plano.PlanoDtos.PlanoView;
import br.umc.nutria.plano.PlanoService;
import br.umc.nutria.profissional.ProfissionalDtos.NovaConsultaRequest;
import br.umc.nutria.profissional.ProfissionalDtos.NovoPacienteRequest;
import br.umc.nutria.profissional.ProfissionalDtos.NovoProfissionalRequest;
import br.umc.nutria.profissional.ProfissionalDtos.PacienteDetalheView;
import br.umc.nutria.profissional.ProfissionalDtos.PacienteItem;
import br.umc.nutria.profissional.ProfissionalDtos.PainelView;
import br.umc.nutria.registro.RegistroService;
import br.umc.nutria.registro.RegistroService.EvolucaoView;
import br.umc.nutria.usuario.Perfil;
import br.umc.nutria.usuario.UsuarioRepository;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.Period;
import java.time.temporal.ChronoUnit;
import java.util.List;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ProfissionalService {

    static final String AGUARDANDO_ENVIO = "AGUARDANDO_ENVIO";
    static final String AVALIACAO_PENDENTE = "AVALIACAO_PENDENTE";
    static final String EM_ACOMPANHAMENTO = "EM_ACOMPANHAMENTO";

    private final PacienteRepository pacientes;
    private final UsuarioRepository usuarios;
    private final ProfissionalRepository profissionais;
    private final ConsultaRepository consultas;
    private final PlanoService planos;
    private final RegistroService registros;
    private final AuthService auth;
    private final SessoesAtivas sessoes;

    public ProfissionalService(PacienteRepository pacientes, UsuarioRepository usuarios,
                               ProfissionalRepository profissionais, ConsultaRepository consultas,
                               PlanoService planos, RegistroService registros, AuthService auth,
                               SessoesAtivas sessoes) {
        this.pacientes = pacientes;
        this.usuarios = usuarios;
        this.profissionais = profissionais;
        this.consultas = consultas;
        this.planos = planos;
        this.registros = registros;
        this.auth = auth;
        this.sessoes = sessoes;
    }

    @Transactional(readOnly = true)
    public List<PacienteItem> listar(int profissionalId, String busca) {
        return pacientes.listarDoProfissional(profissionalId, busca).stream().map(ProfissionalService::item).toList();
    }

    @Transactional(readOnly = true)
    public PainelView painel(int profissionalId) {
        List<PacienteItem> lista = listar(profissionalId, "");
        int acompanhamento = (int) lista.stream().filter(p -> EM_ACOMPANHAMENTO.equals(p.status())).count();
        int pendentes = (int) lista.stream().filter(p -> AVALIACAO_PENDENTE.equals(p.status())).count();
        int aguardando = (int) lista.stream().filter(p -> AGUARDANDO_ENVIO.equals(p.status())).count();
        return new PainelView(lista.size(), acompanhamento, pendentes, aguardando,
                lista.stream().limit(6).toList(), consultas.ultimasAtualizacoes(profissionalId));
    }

    @Transactional
    public int cadastrarPaciente(int profissionalId, NovoPacienteRequest dados) {
        validarNascimento(dados.dataNasc());
        String email = AuthService.normalizarEmail(dados.email());
        if (usuarios.emailEmUso(email)) {
            throw ApiException.conflito("Já existe um cadastro com este e-mail.");
        }
        if (pacientes.cpfEmUso(dados.cpf())) {
            throw ApiException.conflito("Já existe um paciente com este CPF.");
        }
        String nome = limparNome(dados.nome());
        int usuarioId = usuarios.inserir(nome, email, auth.senhaInutilizavel(), dados.telefone(), Perfil.PACIENTE);
        pacientes.inserir(usuarioId, profissionalId, dados.cpf(), dados.dataNasc(), dados.altura(), dados.peso(),
                textoOpcional(dados.objetivo()));
        auth.enviarConvite(usuarioId, nome, email);
        return usuarioId;
    }

    @Transactional
    public void reenviarConvite(int profissionalId, int pacienteId) {
        PacienteDados paciente = doProfissional(profissionalId, pacienteId);
        auth.enviarConvite(paciente.id(), paciente.nome(), paciente.email());
    }

    @Transactional
    public void desativarPaciente(int profissionalId, int pacienteId) {
        doProfissional(profissionalId, pacienteId);
        pacientes.desativar(pacienteId);
        usuarios.alterarSituacao(pacienteId, false);
        sessoes.encerrarTodas(pacienteId);
    }

    @Transactional(readOnly = true)
    public PacienteDetalheView detalhe(int profissionalId, int pacienteId) {
        PacienteDados p = doProfissional(profissionalId, pacienteId);
        EvolucaoView evolucao = registros.evolucao(pacienteId);
        PlanoView plano = planos.montar(pacienteId).orElse(null);
        String status = status(!evolucao.registros().isEmpty(), plano != null, plano != null && plano.aprovado());
        Integer idade = p.dataNasc() == null ? null : Period.between(p.dataNasc(), LocalDate.now()).getYears();
        return new PacienteDetalheView(p.id(), p.nome(), p.email(), p.telefone(), mascararCpf(p.cpf()), p.dataNasc(),
                idade, p.altura(), p.peso(), p.objetivo(), p.rotina(), p.restricaoAlimentar(), p.dataConsentimento(),
                status, evolucao.registros(), evolucao.composicaoAtual(), evolucao.variacao(), plano,
                consultas.listar(pacienteId, profissionalId));
    }

    @Transactional
    public PlanoView salvarPlano(int profissionalId, int pacienteId, br.umc.nutria.plano.PlanoDtos.PlanoRequest dados) {
        doProfissional(profissionalId, pacienteId);
        return planos.salvar(pacienteId, dados);
    }

    @Transactional
    public PlanoView aprovarPlano(int profissionalId, int pacienteId, br.umc.nutria.plano.PlanoDtos.AprovarRequest dados) {
        doProfissional(profissionalId, pacienteId);
        if (!dados.revisado()) {
            throw ApiException.invalido("Confirme que revisou o plano antes de aprovar.");
        }
        return planos.aprovar(pacienteId, profissionalId, dados.observacao());
    }

    @Transactional
    public Consulta registrarConsulta(int profissionalId, int pacienteId, NovaConsultaRequest dados) {
        doProfissional(profissionalId, pacienteId);
        LocalDateTime agora = LocalDateTime.now();
        if (dados.dataHora().isBefore(agora.minusYears(1)) || dados.dataHora().isAfter(agora.plusYears(1))) {
            throw ApiException.invalido("A data da consulta deve estar no intervalo de um ano.");
        }
        LocalDateTime dataHora = dados.dataHora().truncatedTo(ChronoUnit.MINUTES);
        String observacao = textoOpcional(dados.observacao());
        int id = consultas.inserir(pacienteId, profissionalId, dataHora, observacao);
        return new Consulta(id, dataHora, observacao);
    }

    @Transactional(readOnly = true)
    public Resource foto(int profissionalId, int pacienteId, int fotoId) {
        doProfissional(profissionalId, pacienteId);
        return registros.foto(pacienteId, fotoId);
    }

    @Transactional(readOnly = true)
    public List<ProfissionalRepository.MembroEquipe> equipe() {
        return profissionais.equipe();
    }

    @Transactional(readOnly = true)
    public ProfissionalRepository.Indicadores indicadores() {
        return profissionais.indicadoresGerais();
    }

    @Transactional
    public int cadastrarProfissional(NovoProfissionalRequest dados) {
        String email = AuthService.normalizarEmail(dados.email());
        if (usuarios.emailEmUso(email)) {
            throw ApiException.conflito("Já existe um cadastro com este e-mail.");
        }
        if (profissionais.crnEmUso(dados.crnNumero(), dados.crnRegional())) {
            throw ApiException.conflito("Este CRN já está cadastrado.");
        }
        String nome = limparNome(dados.nome());
        int usuarioId = usuarios.inserir(nome, email, auth.senhaInutilizavel(), dados.telefone(), Perfil.PROFISSIONAL);
        profissionais.inserir(usuarioId, dados.crnNumero(), dados.crnRegional());
        auth.enviarConvite(usuarioId, nome, email);
        return usuarioId;
    }

    private PacienteDados doProfissional(int profissionalId, int pacienteId) {
        return pacientes.buscarDoProfissional(profissionalId, pacienteId)
                .orElseThrow(() -> ApiException.naoEncontrado("Paciente não encontrado."));
    }

    static PacienteItem item(PacienteResumo r) {
        return new PacienteItem(r.id(), r.nome(), r.email(), r.objetivo(),
                status(r.ultimoRegistro() != null, r.temPlano(), r.planoAprovado()),
                r.ultimoRegistro(), r.dataConsentimento() != null);
    }

    static String status(boolean temRegistro, boolean temPlano, boolean aprovado) {
        if (!temRegistro) {
            return AGUARDANDO_ENVIO;
        }
        return temPlano && aprovado ? EM_ACOMPANHAMENTO : AVALIACAO_PENDENTE;
    }

    public static String mascararCpfPublico(String cpf) {
        return mascararCpf(cpf);
    }

    static String mascararCpf(String cpf) {
        if (cpf == null || cpf.length() != 11) {
            return null;
        }
        return "***." + cpf.substring(3, 6) + "." + cpf.substring(6, 9) + "-**";
    }

    static String limparNome(String nome) {
        return nome.trim().replaceAll("\\s+", " ");
    }

    static String textoOpcional(String texto) {
        return texto == null || texto.isBlank() ? null : texto.trim();
    }

    static void validarNascimento(LocalDate data) {
        if (data.isBefore(LocalDate.now().minusYears(120))) {
            throw ApiException.invalido("Data de nascimento inválida.");
        }
    }
}
