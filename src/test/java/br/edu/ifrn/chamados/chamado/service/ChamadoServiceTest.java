package br.edu.ifrn.chamados.chamado.service;

import br.edu.ifrn.chamados.categoria.model.Categoria;
import br.edu.ifrn.chamados.categoria.service.CategoriaService;
import br.edu.ifrn.chamados.chamado.dto.ChamadoFiltro;
import br.edu.ifrn.chamados.chamado.dto.ChamadoRequest;
import br.edu.ifrn.chamados.chamado.dto.ChamadoResponse;
import br.edu.ifrn.chamados.chamado.dto.InteracaoRequest;
import br.edu.ifrn.chamados.chamado.dto.InteracaoResponse;
import br.edu.ifrn.chamados.chamado.dto.ResolverRequest;
import br.edu.ifrn.chamados.chamado.mapper.ChamadoMapper;
import br.edu.ifrn.chamados.chamado.mapper.ChamadoMapperImpl;
import br.edu.ifrn.chamados.chamado.mapper.InteracaoMapper;
import br.edu.ifrn.chamados.chamado.mapper.InteracaoMapperImpl;
import br.edu.ifrn.chamados.chamado.model.Chamado;
import br.edu.ifrn.chamados.chamado.model.Prioridade;
import br.edu.ifrn.chamados.chamado.model.StatusChamado;
import br.edu.ifrn.chamados.chamado.repository.ChamadoRepository;
import br.edu.ifrn.chamados.chamado.repository.InteracaoRepository;
import br.edu.ifrn.chamados.comum.exception.RecursoNaoEncontradoException;
import br.edu.ifrn.chamados.comum.exception.RegraNegocioException;
import br.edu.ifrn.chamados.setor.model.Setor;
import br.edu.ifrn.chamados.usuario.model.TipoUsuario;
import br.edu.ifrn.chamados.usuario.model.Usuario;
import br.edu.ifrn.chamados.usuario.service.UsuarioService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.InjectMocks;
import org.mockito.Spy;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;
import java.time.LocalDateTime;
import java.util.Optional;
import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ChamadoServiceTest {
    @Mock ChamadoRepository chamados;
    @Mock InteracaoRepository interacoes;
    @Mock UsuarioService usuarios;
    @Mock CategoriaService categorias;
    @Spy InteracaoMapper interacaoMapper = new InteracaoMapperImpl();
    @Spy ChamadoMapper mapper = new ChamadoMapperImpl(interacaoMapper);
    @InjectMocks ChamadoService servico;
    private Usuario solicitante;
    private Usuario outroSolicitante;
    private Usuario tecnico;
    private Usuario tecnicoOutroSetor;
    private Usuario admin;
    private Categoria categoria;
    private Chamado chamado;

    @BeforeEach
    void preparar() {
        Setor setor = new Setor();
        setor.setId(1L);
        setor.setNome("COTIC");
        setor.setSigla("COTIC");
        Setor manutencao = new Setor();
        manutencao.setId(2L);
        solicitante = usuario(1L, TipoUsuario.SOLICITANTE, null);
        outroSolicitante = usuario(2L, TipoUsuario.SOLICITANTE, null);
        tecnico = usuario(3L, TipoUsuario.TECNICO, setor);
        tecnicoOutroSetor = usuario(4L, TipoUsuario.TECNICO, manutencao);
        admin = usuario(5L, TipoUsuario.ADMIN, null);
        categoria = new Categoria();
        categoria.setId(1L);
        categoria.setNome("Redes");
        categoria.setSetor(setor);
        chamado = new Chamado();
        chamado.setId(1L);
        chamado.setSolicitante(solicitante);
        chamado.setCategoria(categoria);
        chamado.setStatus(StatusChamado.ABERTO);
    }

    private Usuario usuario(Long id, TipoUsuario tipo, Setor setor) {
        Usuario usuario = new Usuario();
        usuario.setId(id);
        usuario.setTipo(tipo);
        usuario.setSetor(setor);
        return usuario;
    }

    private void prepararAlteracao() {
        when(chamados.buscarParaAtualizar(1L)).thenReturn(Optional.of(chamado));
    }

    private void permitirSalvar() {
        when(chamados.saveAndFlush(any())).thenAnswer(invocacao -> invocacao.getArgument(0));
    }

    @Test
    void solicitanteAbreChamadoComValoresPadrao() {
        when(usuarios.obter(1L)).thenReturn(solicitante);
        when(categorias.obter(1L)).thenReturn(categoria);
        permitirSalvar();
        LocalDateTime antes = LocalDateTime.now();
        ChamadoResponse resposta = servico.abrir(new ChamadoRequest("Internet", "Sem conexão", "Sala 1", null, 1L), solicitante);
        assertThat(resposta.status()).isEqualTo(StatusChamado.ABERTO);
        assertThat(resposta.prioridade()).isEqualTo(Prioridade.MEDIA);
        assertThat(resposta.dataAbertura()).isBetween(antes, LocalDateTime.now());
        assertThat(resposta.tecnicoId()).isNull();
        assertThat(resposta.tecnicoNome()).isNull();
        assertThat(resposta.categoriaNome()).isEqualTo("Redes");
        assertThat(resposta.setorNome()).isEqualTo("COTIC");
        assertThat(resposta.solicitanteId()).isEqualTo(1L);
        assertThat(resposta.dataFechamento()).isNull();
    }

    @Test
    void preservaPrioridadeInformada() {
        when(usuarios.obter(1L)).thenReturn(solicitante);
        when(categorias.obter(1L)).thenReturn(categoria);
        permitirSalvar();
        assertThat(servico.abrir(new ChamadoRequest("Internet", "Sem conexão", "Sala 1", Prioridade.ALTA, 1L), solicitante)
                .prioridade()).isEqualTo(Prioridade.ALTA);
    }

    @Test
    void tecnicoNaoAbreChamado() {
        when(usuarios.obter(3L)).thenReturn(tecnico);
        assertThatThrownBy(() -> servico.abrir(new ChamadoRequest("A", "B", "C", null, 1L), tecnico))
                .isInstanceOf(RegraNegocioException.class);
        verify(chamados, never()).saveAndFlush(any());
    }

    // --- buscar: dono do recurso ---

    @Test
    void donoAdminETecnicoDoSetorVeemOChamado() {
        when(chamados.findById(1L)).thenReturn(Optional.of(chamado));
        for (Usuario usuario : new Usuario[]{solicitante, admin, tecnico}) {
            assertThat(servico.buscar(1L, usuario).chamado().id()).isEqualTo(1L);
        }
    }

    @Test
    void outroSolicitanteETecnicoDeOutroSetorRecebem403() {
        when(chamados.findById(1L)).thenReturn(Optional.of(chamado));
        for (Usuario usuario : new Usuario[]{outroSolicitante, tecnicoOutroSetor}) {
            assertThatThrownBy(() -> servico.buscar(1L, usuario)).isInstanceOf(AccessDeniedException.class);
        }
    }

    // --- listar: filtro forçado pelo perfil ---

    private static ChamadoFiltro filtroAplicado(Usuario usuario, ChamadoFiltro pedido) {
        return ChamadoService.filtroDoPerfil(pedido, usuario);
    }

    private static ChamadoFiltro filtro(Long setorId, Long solicitanteId) {
        return new ChamadoFiltro(null, null, setorId, null, solicitanteId, null, null, null);
    }

    @Test
    void solicitanteSoListaOsProprios() {
        assertThat(filtroAplicado(solicitante, filtro(null, 2L)).solicitanteId()).isEqualTo(1L);
    }

    @Test
    void tecnicoSoListaOsDoSetor() {
        assertThat(filtroAplicado(tecnico, filtro(2L, null)).setorId()).isEqualTo(1L);
    }

    @Test
    void adminUsaOsFiltrosInformados() {
        ChamadoFiltro pedido = filtro(2L, 2L);
        assertThat(filtroAplicado(admin, pedido)).isEqualTo(pedido);
    }

    // --- assumir ---

    @Test
    void tecnicoDoSetorAssumeChamado() {
        prepararAlteracao();
        permitirSalvar();
        when(usuarios.obter(3L)).thenReturn(tecnico);
        ChamadoResponse resposta = servico.assumir(1L, tecnico);
        assertThat(resposta.status()).isEqualTo(StatusChamado.EM_ATENDIMENTO);
        assertThat(resposta.tecnicoId()).isEqualTo(3L);
    }

    @Test
    void tecnicoDeOutroSetorNaoAssume() {
        prepararAlteracao();
        when(usuarios.obter(4L)).thenReturn(tecnicoOutroSetor);
        assertThatThrownBy(() -> servico.assumir(1L, tecnicoOutroSetor))
                .isInstanceOf(RegraNegocioException.class).hasMessageContaining("setor");
    }

    @Test
    void solicitanteNaoAssume() {
        prepararAlteracao();
        when(usuarios.obter(1L)).thenReturn(solicitante);
        assertThatThrownBy(() -> servico.assumir(1L, solicitante)).isInstanceOf(RegraNegocioException.class);
    }

    @ParameterizedTest
    @EnumSource(value = StatusChamado.class, names = {"EM_ATENDIMENTO", "RESOLVIDO", "CANCELADO"})
    void naoAssumeChamadoForaDoStatusAberto(StatusChamado status) {
        prepararAlteracao();
        chamado.setStatus(status);
        when(usuarios.obter(3L)).thenReturn(tecnico);
        assertThatThrownBy(() -> servico.assumir(1L, tecnico)).isInstanceOf(RegraNegocioException.class)
                .hasMessageContaining("status");
    }

    // --- resolver ---

    @Test
    void tecnicoAtribuidoResolveComSolucao() {
        prepararAlteracao();
        permitirSalvar();
        chamado.setStatus(StatusChamado.EM_ATENDIMENTO);
        chamado.setTecnico(tecnico);
        ChamadoResponse resposta = servico.resolver(1L, new ResolverRequest(" Conexão reparada "), tecnico);
        assertThat(resposta.status()).isEqualTo(StatusChamado.RESOLVIDO);
        assertThat(resposta.solucao()).isEqualTo("Conexão reparada");
        assertThat(resposta.dataFechamento()).isNotNull();
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"   "})
    void rejeitaResolucaoSemSolucao(String solucao) {
        prepararAlteracao();
        chamado.setStatus(StatusChamado.EM_ATENDIMENTO);
        chamado.setTecnico(tecnico);
        assertThatThrownBy(() -> servico.resolver(1L, new ResolverRequest(solucao), tecnico))
                .isInstanceOf(RegraNegocioException.class);
    }

    @Test
    void quemNaoEhOTecnicoAtribuidoRecebe403AoResolver() {
        prepararAlteracao();
        chamado.setStatus(StatusChamado.EM_ATENDIMENTO);
        chamado.setTecnico(tecnico);
        Usuario colega = usuario(6L, TipoUsuario.TECNICO, tecnico.getSetor());
        assertThatThrownBy(() -> servico.resolver(1L, new ResolverRequest("Reparado"), colega))
                .isInstanceOf(AccessDeniedException.class);
        verify(chamados, never()).saveAndFlush(any());
    }

    @ParameterizedTest
    @EnumSource(value = StatusChamado.class, names = {"RESOLVIDO", "CANCELADO"})
    void naoResolveForaDeAtendimento(StatusChamado status) {
        prepararAlteracao();
        chamado.setStatus(status);
        chamado.setTecnico(tecnico);
        assertThatThrownBy(() -> servico.resolver(1L, new ResolverRequest("Reparado"), tecnico))
                .isInstanceOf(RegraNegocioException.class);
    }

    // --- cancelar ---

    @Test
    void solicitanteCancelaAberto() {
        prepararAlteracao();
        permitirSalvar();
        ChamadoResponse resposta = servico.cancelar(1L, solicitante);
        assertThat(resposta.status()).isEqualTo(StatusChamado.CANCELADO);
        assertThat(resposta.dataFechamento()).isNotNull();
    }

    @Test
    void outroSolicitanteRecebe403AoCancelar() {
        prepararAlteracao();
        assertThatThrownBy(() -> servico.cancelar(1L, outroSolicitante)).isInstanceOf(AccessDeniedException.class);
    }

    @Test
    void naoDonoRecebe403MesmoComChamadoForaDoStatusAberto() {
        prepararAlteracao();
        chamado.setStatus(StatusChamado.RESOLVIDO);
        assertThatThrownBy(() -> servico.cancelar(1L, outroSolicitante)).isInstanceOf(AccessDeniedException.class);
    }

    @ParameterizedTest
    @EnumSource(value = StatusChamado.class, names = {"EM_ATENDIMENTO", "RESOLVIDO", "CANCELADO"})
    void naoCancelaForaDoStatusAberto(StatusChamado status) {
        prepararAlteracao();
        chamado.setStatus(status);
        assertThatThrownBy(() -> servico.cancelar(1L, solicitante)).isInstanceOf(RegraNegocioException.class);
    }

    // --- interagir ---

    @ParameterizedTest
    @EnumSource(value = StatusChamado.class, names = {"RESOLVIDO", "CANCELADO"})
    void finalizadoNaoAceitaInteracoes(StatusChamado status) {
        prepararAlteracao();
        chamado.setStatus(status);
        assertThatThrownBy(() -> servico.interagir(1L, new InteracaoRequest("Texto"), solicitante))
                .isInstanceOf(RegraNegocioException.class);
        verifyNoInteractions(interacoes);
    }

    @Test
    void usuarioSemVinculoRecebe403AoInteragir() {
        prepararAlteracao();
        assertThatThrownBy(() -> servico.interagir(1L, new InteracaoRequest("Texto"), outroSolicitante))
                .isInstanceOf(AccessDeniedException.class);
        verifyNoInteractions(interacoes);
    }

    @Test
    void tecnicoAindaNaoAtribuidoRecebe403AoInteragir() {
        prepararAlteracao();
        assertThatThrownBy(() -> servico.interagir(1L, new InteracaoRequest("Texto"), tecnico))
                .isInstanceOf(AccessDeniedException.class);
    }

    @ParameterizedTest
    @ValueSource(longs = {1L, 3L})
    void participantesInteragem(Long autorId) {
        prepararAlteracao();
        chamado.setTecnico(tecnico);
        chamado.setStatus(StatusChamado.EM_ATENDIMENTO);
        Usuario autor = autorId == 1L ? solicitante : tecnico;
        when(usuarios.obter(autorId)).thenReturn(autor);
        when(interacoes.saveAndFlush(any())).thenAnswer(invocacao -> invocacao.getArgument(0));
        InteracaoResponse resposta = servico.interagir(1L, new InteracaoRequest("Texto"), autor);
        assertThat(resposta.autorId()).isEqualTo(autorId);
        assertThat(resposta.dataHora()).isNotNull();
    }

    @Test
    void chamadoInexistenteRetornaExcecaoPropria() {
        when(chamados.buscarParaAtualizar(9L)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> servico.cancelar(9L, solicitante))
                .isInstanceOf(RecursoNaoEncontradoException.class);
    }
}
