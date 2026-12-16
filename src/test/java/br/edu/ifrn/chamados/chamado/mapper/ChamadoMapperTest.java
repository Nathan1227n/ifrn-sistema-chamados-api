package br.edu.ifrn.chamados.chamado.mapper;

import br.edu.ifrn.chamados.categoria.model.Categoria;
import br.edu.ifrn.chamados.chamado.dto.ChamadoDetalheResponse;
import br.edu.ifrn.chamados.chamado.dto.ChamadoRequest;
import br.edu.ifrn.chamados.chamado.dto.ChamadoResponse;
import br.edu.ifrn.chamados.chamado.model.Chamado;
import br.edu.ifrn.chamados.chamado.model.Interacao;
import br.edu.ifrn.chamados.chamado.model.Prioridade;
import br.edu.ifrn.chamados.setor.model.Setor;
import br.edu.ifrn.chamados.usuario.model.Usuario;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import static org.assertj.core.api.Assertions.*;

class ChamadoMapperTest {
    private final ChamadoMapper mapper = new ChamadoMapperImpl(new InteracaoMapperImpl());
    private Chamado chamado;

    @BeforeEach
    void preparar() {
        Setor setor = new Setor();
        setor.setId(1L);
        setor.setNome("COTIC");
        Categoria categoria = new Categoria();
        categoria.setId(2L);
        categoria.setNome("Redes");
        categoria.setSetor(setor);
        Usuario solicitante = new Usuario();
        solicitante.setId(3L);
        solicitante.setNome("Ana");
        chamado = new Chamado();
        chamado.setId(10L);
        chamado.setCategoria(categoria);
        chamado.setSolicitante(solicitante);
    }

    @Test
    void toResponseAchataRelacionamentosETecnicoAusenteViraNulo() {
        ChamadoResponse resposta = mapper.toResponse(chamado);
        assertThat(resposta.categoriaId()).isEqualTo(2L);
        assertThat(resposta.categoriaNome()).isEqualTo("Redes");
        assertThat(resposta.setorId()).isEqualTo(1L);
        assertThat(resposta.setorNome()).isEqualTo("COTIC");
        assertThat(resposta.solicitanteNome()).isEqualTo("Ana");
        assertThat(resposta.tecnicoId()).isNull();
        assertThat(resposta.tecnicoNome()).isNull();
    }

    @Test
    void toDetalheResponseIncluiInteracoesComAutorAchatado() {
        Interacao interacao = new Interacao();
        interacao.setTexto("Oi");
        interacao.setAutor(chamado.getSolicitante());
        chamado.getInteracoes().add(interacao);
        ChamadoDetalheResponse detalhe = mapper.toDetalheResponse(chamado);
        assertThat(detalhe.chamado().id()).isEqualTo(10L);
        assertThat(detalhe.interacoes()).singleElement()
                .satisfies(i -> assertThat(i.autorNome()).isEqualTo("Ana"));
    }

    @Test
    void toEntityCopiaSoOQueOClienteDefine() {
        Chamado novo = mapper.toEntity(new ChamadoRequest(" Internet ", " Sem conexão ", " Sala 1 ",
                Prioridade.ALTA, 2L, 3L));
        assertThat(novo.getTitulo()).isEqualTo("Internet");
        assertThat(novo.getDescricao()).isEqualTo("Sem conexão");
        assertThat(novo.getLocal()).isEqualTo("Sala 1");
        assertThat(novo.getPrioridade()).isEqualTo(Prioridade.ALTA);
        assertThat(novo.getId()).isNull();
        assertThat(novo.getStatus()).isNull();
        assertThat(novo.getCategoria()).isNull();
        assertThat(novo.getSolicitante()).isNull();
    }
}
