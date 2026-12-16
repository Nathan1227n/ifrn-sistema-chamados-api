package br.edu.ifrn.chamados.chamado.controller;

import br.edu.ifrn.chamados.chamado.dto.ChamadoDetalheResponse;
import br.edu.ifrn.chamados.chamado.dto.ChamadoFiltro;
import br.edu.ifrn.chamados.chamado.dto.ChamadoRequest;
import br.edu.ifrn.chamados.chamado.dto.ChamadoResponse;
import br.edu.ifrn.chamados.chamado.dto.InteracaoRequest;
import br.edu.ifrn.chamados.chamado.dto.InteracaoResponse;
import br.edu.ifrn.chamados.chamado.dto.ResolverRequest;
import br.edu.ifrn.chamados.chamado.service.ChamadoService;
import br.edu.ifrn.chamados.comum.paginacao.PaginaResposta;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import java.net.URI;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import br.edu.ifrn.chamados.usuario.model.Usuario;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/chamados")
@RequiredArgsConstructor
public class ChamadoController {
    private final ChamadoService chamados;

    @PostMapping
    public ResponseEntity<ChamadoResponse> abrir(@RequestBody @Valid ChamadoRequest entrada,
            @AuthenticationPrincipal Usuario usuario) {
        ChamadoResponse resposta = chamados.abrir(entrada, usuario);
        return ResponseEntity.created(URI.create("/chamados/" + resposta.id())).body(resposta);
    }

    @GetMapping
    public PaginaResposta<ChamadoResponse> listar(@Valid @ModelAttribute ChamadoFiltro filtro, Pageable pagina,
            @AuthenticationPrincipal Usuario usuario) {
        return chamados.listar(filtro, usuario, pagina);
    }

    @GetMapping("/{id}")
    public ChamadoDetalheResponse buscar(@PathVariable @Positive Long id, @AuthenticationPrincipal Usuario usuario) {
        return chamados.buscar(id, usuario);
    }

    /**
     * O controller só repassa o usuário logado ({@code @AuthenticationPrincipal}, lido do SecurityContextHolder
     * preenchido pelo filtro JWT). O perfil é conferido aqui; dono do recurso e técnico atribuído, no service.
     */
    @PreAuthorize("hasRole('TECNICO')")
    @PatchMapping("/{id}/assumir")
    public ChamadoResponse assumir(@PathVariable @Positive Long id, @AuthenticationPrincipal Usuario usuario) {
        return chamados.assumir(id, usuario);
    }

    @PreAuthorize("hasRole('TECNICO')")
    @PatchMapping("/{id}/resolver")
    public ChamadoResponse resolver(@PathVariable @Positive Long id, @RequestBody @Valid ResolverRequest entrada,
            @AuthenticationPrincipal Usuario usuario) {
        return chamados.resolver(id, entrada, usuario);
    }

    @PreAuthorize("hasRole('SOLICITANTE')")
    @PatchMapping("/{id}/cancelar")
    public ChamadoResponse cancelar(@PathVariable @Positive Long id, @AuthenticationPrincipal Usuario usuario) {
        return chamados.cancelar(id, usuario);
    }

    @PreAuthorize("hasAnyRole('SOLICITANTE', 'TECNICO')")
    @PostMapping("/{id}/interacoes")
    public ResponseEntity<InteracaoResponse> interagir(@PathVariable @Positive Long id,
            @RequestBody @Valid InteracaoRequest entrada, @AuthenticationPrincipal Usuario usuario) {
        InteracaoResponse resposta = chamados.interagir(id, entrada, usuario);
        return ResponseEntity.created(URI.create("/chamados/" + id)).body(resposta);
    }
}
