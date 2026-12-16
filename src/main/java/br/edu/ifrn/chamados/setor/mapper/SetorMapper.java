package br.edu.ifrn.chamados.setor.mapper;

import br.edu.ifrn.chamados.comum.mapper.TextoMapper;
import br.edu.ifrn.chamados.setor.dto.SetorRequest;
import br.edu.ifrn.chamados.setor.dto.SetorResponse;
import br.edu.ifrn.chamados.setor.model.Setor;
import java.util.List;
import org.mapstruct.InheritConfiguration;
import org.mapstruct.InjectionStrategy;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;
import org.mapstruct.ReportingPolicy;

@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.ERROR,
        injectionStrategy = InjectionStrategy.CONSTRUCTOR, uses = TextoMapper.class)
public interface SetorMapper {
    SetorResponse toResponse(Setor setor);

    List<SetorResponse> toResponseList(List<Setor> setores);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "categorias", ignore = true)
    @Mapping(target = "tecnicos", ignore = true)
    @Mapping(target = "nome", qualifiedByName = "aparar")
    @Mapping(target = "sigla", qualifiedByName = "maiusculo")
    Setor toEntity(SetorRequest request);

    @InheritConfiguration(name = "toEntity")
    void atualizar(SetorRequest request, @MappingTarget Setor setor);
}
