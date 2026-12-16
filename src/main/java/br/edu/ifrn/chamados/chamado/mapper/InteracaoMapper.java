package br.edu.ifrn.chamados.chamado.mapper;

import br.edu.ifrn.chamados.chamado.dto.InteracaoRequest;
import br.edu.ifrn.chamados.chamado.dto.InteracaoResponse;
import br.edu.ifrn.chamados.chamado.model.Interacao;
import br.edu.ifrn.chamados.comum.mapper.TextoMapper;
import java.util.List;
import org.mapstruct.InjectionStrategy;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.ReportingPolicy;

@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.ERROR,
        injectionStrategy = InjectionStrategy.CONSTRUCTOR, uses = TextoMapper.class)
public interface InteracaoMapper {
    @Mapping(target = "autorId", source = "autor.id")
    @Mapping(target = "autorNome", source = "autor.nome")
    InteracaoResponse toResponse(Interacao interacao);

    List<InteracaoResponse> toResponseList(List<Interacao> interacoes);

    /** Data/hora, chamado e autor são definidos pelo service. */
    @Mapping(target = "id", ignore = true)
    @Mapping(target = "dataHora", ignore = true)
    @Mapping(target = "chamado", ignore = true)
    @Mapping(target = "autor", ignore = true)
    @Mapping(target = "texto", qualifiedByName = "aparar")
    Interacao toEntity(InteracaoRequest request);
}
