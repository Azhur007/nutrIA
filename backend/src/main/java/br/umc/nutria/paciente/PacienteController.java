package br.umc.nutria.paciente;

import br.umc.nutria.auth.UsuarioAutenticado;
import br.umc.nutria.comum.ApiException;
import br.umc.nutria.comum.Fotos;
import br.umc.nutria.paciente.PacienteDtos.HomeView;
import br.umc.nutria.paciente.PacienteDtos.NutricionistaView;
import br.umc.nutria.paciente.PacienteDtos.PerfilRequest;
import br.umc.nutria.paciente.PacienteDtos.PerfilView;
import br.umc.nutria.paciente.PacienteDtos.PrimeirosPassosRequest;
import br.umc.nutria.plano.PlanoDtos.PlanoView;
import br.umc.nutria.registro.EstimativaRepository.Medidas;
import br.umc.nutria.registro.RegistroService;
import br.umc.nutria.registro.RegistroService.EvolucaoView;
import br.umc.nutria.registro.RegistroService.RegistroView;
import jakarta.validation.Valid;
import java.math.BigDecimal;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/paciente")
public class PacienteController {

    private final PacienteService servico;
    private final RegistroService registros;

    public PacienteController(PacienteService servico, RegistroService registros) {
        this.servico = servico;
        this.registros = registros;
    }

    @GetMapping("/home")
    public HomeView home(@AuthenticationPrincipal UsuarioAutenticado eu) {
        return servico.home(eu.id());
    }

    @GetMapping("/plano")
    public PlanoView plano(@AuthenticationPrincipal UsuarioAutenticado eu) {
        return servico.planoVisivel(eu.id())
                .orElseThrow(() -> ApiException.naoEncontrado("Seu plano alimentar ainda está em revisão pela nutricionista."));
    }

    @GetMapping("/evolucao")
    public EvolucaoView evolucao(@AuthenticationPrincipal UsuarioAutenticado eu) {
        return registros.evolucao(eu.id());
    }

    @PostMapping(path = "/registros", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public RegistroView registrar(@AuthenticationPrincipal UsuarioAutenticado eu,
                                  @RequestParam("altura") BigDecimal altura,
                                  @RequestParam("peso") BigDecimal peso,
                                  @RequestParam("tronco") BigDecimal tronco,
                                  @RequestParam("barriga") BigDecimal barriga,
                                  @RequestParam("anteBraco") BigDecimal anteBraco,
                                  @RequestParam("panturrilha") BigDecimal panturrilha,
                                  @RequestParam("coxa") BigDecimal coxa,
                                  @RequestParam("braco") BigDecimal braco,
                                  @RequestParam(name = "autorizacao", defaultValue = "false") boolean autorizacao,
                                  @RequestPart(name = "fotoFrente", required = false) MultipartFile frente,
                                  @RequestPart(name = "fotoLateral", required = false) MultipartFile lateral,
                                  @RequestPart(name = "fotoCostas", required = false) MultipartFile costas) {
        Medidas medidas = new Medidas(altura, peso, tronco, barriga, anteBraco, panturrilha, coxa, braco);
        return registros.registrar(eu.id(), medidas, frente, lateral, costas, autorizacao);
    }

    @GetMapping("/fotos/{fotoId}")
    public ResponseEntity<Resource> foto(@AuthenticationPrincipal UsuarioAutenticado eu,
                                         @PathVariable("fotoId") int fotoId) {
        return Fotos.responder(registros.foto(eu.id(), fotoId));
    }

    @GetMapping("/nutricionista")
    public NutricionistaView nutricionista(@AuthenticationPrincipal UsuarioAutenticado eu) {
        return servico.nutricionista(eu.id());
    }

    @GetMapping("/perfil")
    public PerfilView perfil(@AuthenticationPrincipal UsuarioAutenticado eu) {
        return servico.perfil(eu.id());
    }

    @PutMapping("/perfil")
    public PerfilView atualizarPerfil(@AuthenticationPrincipal UsuarioAutenticado eu,
                                      @Valid @RequestBody PerfilRequest dados) {
        return servico.atualizarPerfil(eu.id(), dados);
    }

    @PutMapping("/primeiros-passos")
    public PerfilView primeirosPassos(@AuthenticationPrincipal UsuarioAutenticado eu,
                                      @Valid @RequestBody PrimeirosPassosRequest dados) {
        return servico.primeirosPassos(eu.id(), dados);
    }
}
