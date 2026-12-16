package br.edu.ifrn.chamados.categoria.mapper;

import br.edu.ifrn.chamados.categoria.dto.CategoriaRequest;
import br.edu.ifrn.chamados.categoria.dto.CategoriaResponse;
import br.edu.ifrn.chamados.categoria.model.Categoria;
import br.edu.ifrn.chamados.comum.mapper.TextoMapper;
import java.util.List;
import org.mapstruct.InheritConfiguration;
import org.mapstruct.InjectionStrategy;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;
import org.mapstruct.ReportingPolicy;

@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.ERROR,
        injectionStrategy = InjectionStrategy.CONSTRUCTOR, uses = TextoMapper.class)
public interface CategoriaMapper {
    @Mapping(target = "setorId", source = "setor.id")
    @Mapping(target = "setorNome", source = "setor.nome")
    CategoriaResponse toResponse(Categoria categoria);

    List<CategoriaResponse> toResponseList(List<Categoria> categorias);

    /** O setor é buscado pelo service a partir de {@code setorId}. */
    @Mapping(target = "id", ignore = true)
    @Mapping(target = "setor", ignore = true)
    @Mapping(target = "chamados", ignore = true)
    @Mapping(target = "nome", qualifiedByName = "aparar")
    Categoria toEntity(CategoriaRequest request);

    @InheritConfiguration(name = "toEntity")
    void atualizar(CategoriaRequest request, @MappingTarget Categoria categoria);
}
