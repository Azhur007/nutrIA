package br.umc.nutria.profissional;

import br.umc.nutria.auth.UsuarioAutenticado;
import br.umc.nutria.comum.ApiException;
import br.umc.nutria.comum.Fotos;
import br.umc.nutria.consulta.ConsultaRepository.Consulta;
import br.umc.nutria.plano.PlanoDtos.AprovarRequest;
import br.umc.nutria.plano.PlanoDtos.PlanoRequest;
import br.umc.nutria.plano.PlanoDtos.PlanoView;
import br.umc.nutria.profissional.ProfissionalDtos.CriadoResponse;
import br.umc.nutria.profissional.ProfissionalDtos.NovaConsultaRequest;
import br.umc.nutria.profissional.ProfissionalDtos.NovoPacienteRequest;
import br.umc.nutria.profissional.ProfissionalDtos.NovoProfissionalRequest;
import br.umc.nutria.profissional.ProfissionalDtos.PacienteDetalheView;
import br.umc.nutria.profissional.ProfissionalDtos.PacienteItem;
import br.umc.nutria.profissional.ProfissionalDtos.PainelView;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/profissional")
public class ProfissionalController {

    private final ProfissionalService servico;

    public ProfissionalController(ProfissionalService servico) {
        this.servico = servico;
    }

    @GetMapping("/painel")
    public PainelView painel(@AuthenticationPrincipal UsuarioAutenticado eu) {
        return servico.painel(eu.id());
    }

    @GetMapping("/pacientes")
    public List<PacienteItem> pacientes(@AuthenticationPrincipal UsuarioAutenticado eu,
                                        @RequestParam(name = "busca", required = false, defaultValue = "") String busca) {
        if (busca.length() > 100) {
            throw ApiException.invalido("Busca muito longa.");
        }
        return servico.listar(eu.id(), busca);
    }

    @PostMapping("/pacientes")
    @ResponseStatus(HttpStatus.CREATED)
    public CriadoResponse cadastrarPaciente(@AuthenticationPrincipal UsuarioAutenticado eu,
                                            @Valid @RequestBody NovoPacienteRequest dados) {
        return new CriadoResponse(servico.cadastrarPaciente(eu.id(), dados));
    }

    @GetMapping("/pacientes/{id}")
    public PacienteDetalheView paciente(@AuthenticationPrincipal UsuarioAutenticado eu, @PathVariable("id") int id) {
        return servico.detalhe(eu.id(), id);
    }

    @DeleteMapping("/pacientes/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void desativar(@AuthenticationPrincipal UsuarioAutenticado eu, @PathVariable("id") int id) {
        servico.desativarPaciente(eu.id(), id);
    }

    @PostMapping("/pacientes/{id}/convite")
    @ResponseStatus(HttpStatus.ACCEPTED)
    public void reenviarConvite(@AuthenticationPrincipal UsuarioAutenticado eu, @PathVariable("id") int id) {
        servico.reenviarConvite(eu.id(), id);
    }

    @PutMapping("/pacientes/{id}/plano")
    public PlanoView salvarPlano(@AuthenticationPrincipal UsuarioAutenticado eu, @PathVariable("id") int id,
                                 @Valid @RequestBody PlanoRequest dados) {
        return servico.salvarPlano(eu.id(), id, dados);
    }

    @PostMapping("/pacientes/{id}/plano/aprovacao")
    public PlanoView aprovarPlano(@AuthenticationPrincipal UsuarioAutenticado eu, @PathVariable("id") int id,
                                  @Valid @RequestBody AprovarRequest dados) {
        return servico.aprovarPlano(eu.id(), id, dados);
    }

    @PostMapping("/pacientes/{id}/consultas")
    @ResponseStatus(HttpStatus.CREATED)
    public Consulta registrarConsulta(@AuthenticationPrincipal UsuarioAutenticado eu, @PathVariable("id") int id,
                                      @Valid @RequestBody NovaConsultaRequest dados) {
        return servico.registrarConsulta(eu.id(), id, dados);
    }

    @GetMapping("/pacientes/{id}/fotos/{fotoId}")
    public ResponseEntity<Resource> foto(@AuthenticationPrincipal UsuarioAutenticado eu, @PathVariable("id") int id,
                                         @PathVariable("fotoId") int fotoId) {
        return Fotos.responder(servico.foto(eu.id(), id, fotoId));
    }

    @GetMapping("/equipe")
    public List<ProfissionalRepository.MembroEquipe> equipe() {
        return servico.equipe();
    }

    @PostMapping("/equipe")
    @ResponseStatus(HttpStatus.CREATED)
    public CriadoResponse cadastrarProfissional(@Valid @RequestBody NovoProfissionalRequest dados) {
        return new CriadoResponse(servico.cadastrarProfissional(dados));
    }

    @GetMapping("/indicadores")
    public ProfissionalRepository.Indicadores indicadores() {
        return servico.indicadores();
    }
}
