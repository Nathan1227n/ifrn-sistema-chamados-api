package br.edu.ifrn.chamados.usuario.mapper;

import br.edu.ifrn.chamados.comum.mapper.TextoMapper;
import br.edu.ifrn.chamados.usuario.dto.UsuarioRequest;
import br.edu.ifrn.chamados.usuario.dto.UsuarioResponse;
import br.edu.ifrn.chamados.usuario.model.Usuario;
import java.util.List;
import org.mapstruct.InheritConfiguration;
import org.mapstruct.InjectionStrategy;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;
import org.mapstruct.ReportingPolicy;

@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.ERROR,
        injectionStrategy = InjectionStrategy.CONSTRUCTOR, uses = TextoMapper.class)
public interface UsuarioMapper {
    @Mapping(target = "setorId", source = "setor.id")
    @Mapping(target = "setorNome", source = "setor.nome")
    UsuarioResponse toResponse(Usuario usuario);

    List<UsuarioResponse> toResponseList(List<Usuario> usuarios);

    /**
     * O setor é buscado pelo service a partir de {@code setorId}, e a senha é gravada
     * pelo service já codificada com BCrypt. {@code ativo} não é definido pelo cliente; {@code authorities} vem do tipo (UserDetails).
     */
    @Mapping(target = "id", ignore = true)
    @Mapping(target = "setor", ignore = true)
    @Mapping(target = "senha", ignore = true)
    @Mapping(target = "ativo", ignore = true)
    @Mapping(target = "authorities", ignore = true)
    @Mapping(target = "nome", qualifiedByName = "aparar")
    @Mapping(target = "email", qualifiedByName = "minusculo")
    @Mapping(target = "matricula", qualifiedByName = "aparar")
    Usuario toEntity(UsuarioRequest request);

    @InheritConfiguration(name = "toEntity")
    void atualizar(UsuarioRequest request, @MappingTarget Usuario usuario);
}
