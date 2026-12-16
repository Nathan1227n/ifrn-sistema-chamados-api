package br.edu.ifrn.chamados.categoria.controller;

import br.edu.ifrn.chamados.categoria.dto.CategoriaRequest;
import br.edu.ifrn.chamados.categoria.dto.CategoriaResponse;
import br.edu.ifrn.chamados.categoria.service.CategoriaService;
import br.edu.ifrn.chamados.comum.paginacao.PaginaResposta;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import java.net.URI;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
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
@RequestMapping("/categorias")
@RequiredArgsConstructor
public class CategoriaController {
    private final CategoriaService categorias;

    @PostMapping
    public ResponseEntity<CategoriaResponse> criar(@RequestBody @Valid CategoriaRequest entrada) {
        CategoriaResponse resposta = categorias.criar(entrada);
        return ResponseEntity.created(URI.create("/categorias/" + resposta.id())).body(resposta);
    }

    @GetMapping
    public PaginaResposta<CategoriaResponse> listar(@RequestParam(required = false) String nome, @RequestParam(required = false) @Positive Long setorId, Pageable pagina) {
        return categorias.listar(nome, setorId, pagina);
    }

    @GetMapping("/{id}")
    public CategoriaResponse buscar(@PathVariable @Positive Long id) {
        return categorias.buscar(id);
    }

    @PutMapping("/{id}")
    public CategoriaResponse atualizar(@PathVariable @Positive Long id, @RequestBody @Valid CategoriaRequest entrada) {
        return categorias.atualizar(id, entrada);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void excluir(@PathVariable @Positive Long id) {
        categorias.excluir(id);
    }
}
