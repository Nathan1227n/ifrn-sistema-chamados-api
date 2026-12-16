package br.edu.ifrn.chamados.chamado.mapper;

import br.edu.ifrn.chamados.chamado.dto.ChamadoDetalheResponse;
import br.edu.ifrn.chamados.chamado.dto.ChamadoRequest;
import br.edu.ifrn.chamados.chamado.dto.ChamadoResponse;
import br.edu.ifrn.chamados.chamado.model.Chamado;
import br.edu.ifrn.chamados.comum.mapper.TextoMapper;
import java.util.List;
import org.mapstruct.InjectionStrategy;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.ReportingPolicy;

@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.ERROR,
        injectionStrategy = InjectionStrategy.CONSTRUCTOR, uses = {InteracaoMapper.class, TextoMapper.class})
public interface ChamadoMapper {
    @Mapping(target = "categoriaId", source = "categoria.id")
    @Mapping(target = "categoriaNome", source = "categoria.nome")
    @Mapping(target = "setorId", source = "categoria.setor.id")
    @Mapping(target = "setorNome", source = "categoria.setor.nome")
    @Mapping(target = "solicitanteId", source = "solicitante.id")
    @Mapping(target = "solicitanteNome", source = "solicitante.nome")
    @Mapping(target = "tecnicoId", source = "tecnico.id")
    @Mapping(target = "tecnicoNome", source = "tecnico.nome")
    ChamadoResponse toResponse(Chamado chamado);

    List<ChamadoResponse> toResponseList(List<Chamado> chamados);

    /** {@code interacoes} é convertido pelo {@link InteracaoMapper#toResponseList(List)}. */
    @Mapping(target = "chamado", source = ".")
    ChamadoDetalheResponse toDetalheResponse(Chamado chamado);

    /**
     * Só copia o que o cliente pode definir. Status, datas, solução e os relacionamentos
     * são regra de negócio e ficam com o service.
     */
    @Mapping(target = "id", ignore = true)
    @Mapping(target = "status", ignore = true)
    @Mapping(target = "dataAbertura", ignore = true)
    @Mapping(target = "dataFechamento", ignore = true)
    @Mapping(target = "solucao", ignore = true)
    @Mapping(target = "solicitante", ignore = true)
    @Mapping(target = "tecnico", ignore = true)
    @Mapping(target = "categoria", ignore = true)
    @Mapping(target = "interacoes", ignore = true)
    @Mapping(target = "titulo", qualifiedByName = "aparar")
    @Mapping(target = "descricao", qualifiedByName = "aparar")
    @Mapping(target = "local", qualifiedByName = "aparar")
    Chamado toEntity(ChamadoRequest request);
}
