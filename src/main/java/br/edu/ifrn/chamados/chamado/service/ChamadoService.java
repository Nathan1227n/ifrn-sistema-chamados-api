package br.edu.ifrn.chamados.chamado.service;

import br.edu.ifrn.chamados.categoria.service.CategoriaService;
import br.edu.ifrn.chamados.chamado.dto.ChamadoDetalheResponse;
import br.edu.ifrn.chamados.chamado.dto.ChamadoFiltro;
import br.edu.ifrn.chamados.chamado.dto.ChamadoRequest;
import br.edu.ifrn.chamados.chamado.dto.ChamadoResponse;
import br.edu.ifrn.chamados.chamado.dto.InteracaoRequest;
import br.edu.ifrn.chamados.chamado.dto.InteracaoResponse;
import br.edu.ifrn.chamados.chamado.dto.ResolverRequest;
import br.edu.ifrn.chamados.chamado.mapper.ChamadoMapper;
import br.edu.ifrn.chamados.chamado.mapper.InteracaoMapper;
import br.edu.ifrn.chamados.chamado.model.Chamado;
import br.edu.ifrn.chamados.chamado.model.Interacao;
import br.edu.ifrn.chamados.chamado.model.Prioridade;
import br.edu.ifrn.chamados.chamado.model.StatusChamado;
import br.edu.ifrn.chamados.chamado.repository.ChamadoRepository;
import br.edu.ifrn.chamados.chamado.repository.InteracaoRepository;
import br.edu.ifrn.chamados.chamado.specification.ChamadoSpecification;
import br.edu.ifrn.chamados.comum.exception.RecursoNaoEncontradoException;
import br.edu.ifrn.chamados.comum.exception.RegraNegocioException;
import br.edu.ifrn.chamados.comum.paginacao.PaginaResposta;
import br.edu.ifrn.chamados.comum.paginacao.Paginacao;
import br.edu.ifrn.chamados.comum.specification.Filtros;
import br.edu.ifrn.chamados.usuario.model.TipoUsuario;
import br.edu.ifrn.chamados.usuario.model.Usuario;
import br.edu.ifrn.chamados.usuario.service.UsuarioService;
import java.time.LocalDateTime;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Quem executa cada ação é o usuário autenticado (vindo do token), nunca um id enviado pelo cliente.
 *
 * <p>Códigos de erro: <b>403</b> ({@link AccessDeniedException}) quando o chamado "não é seu" (solicitante
 * que não é o dono, técnico de outro setor, quem não é o técnico atribuído ou não participa do chamado),
 * conferido antes do status, para não revelar nada do chamado a quem não tem acesso; <b>409</b>
 * ({@link RegraNegocioException}) para regras de negócio: status inválido, solução vazia e, como na v1,
 * técnico de outro setor tentando assumir.
 *
 * <p>O usuário logado chega desligado da sessão do JPA (foi carregado no filtro JWT). Quando ele vira
 * relacionamento de uma entidade, é buscado de novo pelo id dentro da transação.
 */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ChamadoService {
    private final ChamadoRepository chamados;
    private final InteracaoRepository interacoes;
    private final UsuarioService usuarios;
    private final CategoriaService categorias;
    private final ChamadoMapper mapper;
    private final InteracaoMapper interacaoMapper;

    private Chamado obter(Long id) {
        return chamados.findById(id).orElseThrow(() -> new RecursoNaoEncontradoException("Chamado não encontrado"));
    }

    private Chamado obterParaAtualizar(Long id) {
        return chamados.buscarParaAtualizar(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Chamado não encontrado"));
    }

    /** Dono do recurso: ADMIN vê qualquer um; SOLICITANTE só os próprios; TECNICO só os do seu setor. */
    public ChamadoDetalheResponse buscar(Long id, Usuario logado) {
        Chamado chamado = obter(id);
        if (!podeVer(chamado, logado)) {
            throw new AccessDeniedException("Sem acesso a este chamado");
        }
        return mapper.toDetalheResponse(chamado);
    }

    /** O filtro do perfil é forçado e substitui o que vier na query string. */
    public PaginaResposta<ChamadoResponse> listar(ChamadoFiltro filtro, Usuario logado, Pageable pagina) {
        return PaginaResposta.de(chamados.findAll(ChamadoSpecification.filtrar(filtroDoPerfil(filtro, logado)),
                paginaValida(pagina)).map(mapper::toResponse));
    }

    /** Visível no pacote para teste. */
    static ChamadoFiltro filtroDoPerfil(ChamadoFiltro f, Usuario logado) {
        return switch (logado.getTipo()) {
            case ADMIN -> f;
            case SOLICITANTE -> new ChamadoFiltro(f.status(), f.prioridade(), f.setorId(), f.categoriaId(),
                    logado.getId(), f.tecnicoId(), f.dataInicio(), f.dataFim());
            case TECNICO -> new ChamadoFiltro(f.status(), f.prioridade(), setorDoTecnico(logado), f.categoriaId(),
                    f.solicitanteId(), f.tecnicoId(), f.dataInicio(), f.dataFim());
        };
    }

    private static boolean podeVer(Chamado chamado, Usuario logado) {
        return switch (logado.getTipo()) {
            case ADMIN -> true;
            case SOLICITANTE -> mesmoUsuario(chamado.getSolicitante(), logado);
            case TECNICO -> setorDoTecnico(logado).equals(chamado.getCategoria().getSetor().getId());
        };
    }

    /** Técnico sempre tem setor (regra do cadastro); sem setor ele não enxerga nenhum chamado. */
    private static Long setorDoTecnico(Usuario tecnico) {
        if (tecnico.getSetor() == null) {
            throw new AccessDeniedException("Técnico sem setor");
        }
        return tecnico.getSetor().getId();
    }

    private static boolean mesmoUsuario(Usuario usuario, Usuario logado) {
        return usuario != null && usuario.getId().equals(logado.getId());
    }

    public PaginaResposta<ChamadoResponse> listarPorUsuario(Long usuarioId, StatusChamado status, Pageable pagina) {
        Usuario usuario = usuarios.obter(usuarioId);
        String vinculo = usuario.getTipo() == TipoUsuario.SOLICITANTE ? "solicitante.id" : "tecnico.id";
        return PaginaResposta.de(chamados.findAll(Filtros.<Chamado>igual(vinculo, usuarioId)
                .and(Filtros.igual("status", status)), paginaValida(pagina)).map(mapper::toResponse));
    }

    private Pageable paginaValida(Pageable pagina) {
        return Paginacao.validar(pagina, "id", "titulo", "descricao", "local", "prioridade", "status",
                "dataAbertura", "dataFechamento", "categoria.id", "solicitante.id", "tecnico.id");
    }

    @Transactional
    public ChamadoResponse abrir(ChamadoRequest entrada, Usuario logado) {
        Usuario solicitante = usuarios.obter(logado.getId());
        if (solicitante.getTipo() != TipoUsuario.SOLICITANTE) {
            throw new RegraNegocioException("Somente solicitantes podem abrir chamados");
        }
        Chamado chamado = mapper.toEntity(entrada);
        if (chamado.getPrioridade() == null) {
            chamado.setPrioridade(Prioridade.MEDIA);
        }
        chamado.setStatus(StatusChamado.ABERTO);
        chamado.setDataAbertura(LocalDateTime.now());
        chamado.setSolicitante(solicitante);
        chamado.setCategoria(categorias.obter(entrada.categoriaId()));
        return mapper.toResponse(chamados.saveAndFlush(chamado));
    }

    @Transactional
    public ChamadoResponse assumir(Long id, Usuario logado) {
        Chamado chamado = obterParaAtualizar(id);
        Usuario tecnico = usuarios.obter(logado.getId());
        if (tecnico.getTipo() != TipoUsuario.TECNICO) {
            throw new RegraNegocioException("Somente técnicos podem assumir chamados");
        }
        // Regra que impede o técnico de outro setor de assumir: a categoria do chamado define o setor.
        if (tecnico.getSetor() == null
                || !tecnico.getSetor().getId().equals(chamado.getCategoria().getSetor().getId())) {
            throw new RegraNegocioException("Técnico não pertence ao setor responsável");
        }
        exigirStatus(chamado, StatusChamado.ABERTO);
        chamado.setTecnico(tecnico);
        chamado.setStatus(StatusChamado.EM_ATENDIMENTO);
        return mapper.toResponse(chamados.saveAndFlush(chamado));
    }

    @Transactional
    public ChamadoResponse resolver(Long id, ResolverRequest entrada, Usuario logado) {
        Chamado chamado = obterParaAtualizar(id);
        if (!mesmoUsuario(chamado.getTecnico(), logado)) {
            throw new AccessDeniedException("Somente o técnico atribuído pode resolver o chamado");
        }
        exigirStatus(chamado, StatusChamado.EM_ATENDIMENTO);
        if (entrada.solucao() == null || entrada.solucao().isBlank()) {
            throw new RegraNegocioException("A solução é obrigatória");
        }
        chamado.setSolucao(entrada.solucao().trim());
        chamado.setStatus(StatusChamado.RESOLVIDO);
        chamado.setDataFechamento(LocalDateTime.now());
        return mapper.toResponse(chamados.saveAndFlush(chamado));
    }

    @Transactional
    public ChamadoResponse cancelar(Long id, Usuario logado) {
        Chamado chamado = obterParaAtualizar(id);
        if (!mesmoUsuario(chamado.getSolicitante(), logado)) {
            throw new AccessDeniedException("Somente o próprio solicitante pode cancelar o chamado");
        }
        exigirStatus(chamado, StatusChamado.ABERTO);
        chamado.setStatus(StatusChamado.CANCELADO);
        chamado.setDataFechamento(LocalDateTime.now());
        return mapper.toResponse(chamados.saveAndFlush(chamado));
    }

    @Transactional
    public InteracaoResponse interagir(Long id, InteracaoRequest entrada, Usuario logado) {
        Chamado chamado = obterParaAtualizar(id);
        if (!mesmoUsuario(chamado.getSolicitante(), logado) && !mesmoUsuario(chamado.getTecnico(), logado)) {
            throw new AccessDeniedException("Somente o solicitante e o técnico atribuído podem interagir");
        }
        if (chamado.getStatus() == StatusChamado.RESOLVIDO || chamado.getStatus() == StatusChamado.CANCELADO) {
            throw new RegraNegocioException("Chamado finalizado não aceita interações");
        }
        Interacao interacao = interacaoMapper.toEntity(entrada);
        interacao.setDataHora(LocalDateTime.now());
        interacao.setChamado(chamado);
        interacao.setAutor(usuarios.obter(logado.getId()));
        Interacao salva = interacoes.saveAndFlush(interacao);
        chamado.getInteracoes().add(salva);
        return interacaoMapper.toResponse(salva);
    }

    private void exigirStatus(Chamado chamado, StatusChamado esperado) {
        if (chamado.getStatus() != esperado) {
            throw new RegraNegocioException("Operação não permitida para chamado com status " + chamado.getStatus());
        }
    }
}
