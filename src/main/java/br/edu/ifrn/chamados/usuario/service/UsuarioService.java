package br.edu.ifrn.chamados.usuario.service;

import br.edu.ifrn.chamados.chamado.repository.ChamadoRepository;
import br.edu.ifrn.chamados.comum.exception.RecursoNaoEncontradoException;
import br.edu.ifrn.chamados.comum.exception.RegraNegocioException;
import br.edu.ifrn.chamados.comum.mapper.TextoMapper;
import br.edu.ifrn.chamados.comum.paginacao.PaginaResposta;
import br.edu.ifrn.chamados.comum.paginacao.Paginacao;
import br.edu.ifrn.chamados.comum.specification.Filtros;
import br.edu.ifrn.chamados.setor.model.Setor;
import br.edu.ifrn.chamados.setor.service.SetorService;
import br.edu.ifrn.chamados.usuario.dto.UsuarioRequest;
import br.edu.ifrn.chamados.usuario.dto.UsuarioResponse;
import br.edu.ifrn.chamados.usuario.mapper.UsuarioMapper;
import br.edu.ifrn.chamados.usuario.model.TipoUsuario;
import br.edu.ifrn.chamados.usuario.model.Usuario;
import br.edu.ifrn.chamados.usuario.repository.UsuarioRepository;
import java.util.Objects;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class UsuarioService {
    private final UsuarioRepository usuarios;
    private final ChamadoRepository chamados;
    private final SetorService setores;
    private final UsuarioMapper mapper;
    private final PasswordEncoder passwordEncoder;

    public Usuario obter(Long id) {
        return usuarios.findById(id).orElseThrow(() -> new RecursoNaoEncontradoException("Usuário não encontrado"));
    }

    public UsuarioResponse buscar(Long id) {
        return mapper.toResponse(obter(id));
    }

    public PaginaResposta<UsuarioResponse> listar(String nome, TipoUsuario tipo, Long setorId, Pageable pagina) {
        return PaginaResposta.de(usuarios.findAll(Filtros.<Usuario>nomeContem(nome)
                .and(Filtros.igual("tipo", tipo)).and(Filtros.igual("setor.id", setorId)),
                Paginacao.validar(pagina, "id", "nome", "email", "matricula", "tipo", "setor.id"))
                .map(mapper::toResponse));
    }

    @Transactional
    public UsuarioResponse criar(UsuarioRequest entrada) {
        validar(entrada, null);
        Setor setor = setorInformado(entrada);
        Usuario usuario = mapper.toEntity(entrada);
        usuario.setSetor(setor);
        usuario.setSenha(passwordEncoder.encode(entrada.senha()));
        return mapper.toResponse(usuarios.saveAndFlush(usuario));
    }

    @Transactional
    public UsuarioResponse atualizar(Long id, UsuarioRequest entrada) {
        Usuario usuario = obter(id);
        Long setorAtual = usuario.getSetor() == null ? null : usuario.getSetor().getId();
        if ((usuario.getTipo() != entrada.tipo() || !Objects.equals(setorAtual, entrada.setorId()))
                && chamados.existsBySolicitanteIdOrTecnicoId(id, id)) {
            throw new RegraNegocioException("Não é permitido mudar tipo ou setor de usuário com chamados vinculados");
        }
        validar(entrada, id);
        Setor setor = setorInformado(entrada);
        mapper.atualizar(entrada, usuario);
        usuario.setSetor(setor);
        if (StringUtils.hasText(entrada.senha())) {
            usuario.setSenha(passwordEncoder.encode(entrada.senha()));
        }
        return mapper.toResponse(usuarios.saveAndFlush(usuario));
    }

    /**
     * Técnicos são desativados em vez de apagados, para preservar o histórico dos chamados. O técnico
     * desativado não consegue logar, e um token que ele já tenha deixa de valer (o filtro JWT confere
     * {@code isEnabled()} a cada requisição). Desativar de novo é idempotente.
     */
    @Transactional
    public UsuarioResponse desativar(Long id) {
        Usuario usuario = obter(id);
        if (usuario.getTipo() != TipoUsuario.TECNICO) {
            throw new RegraNegocioException("Apenas técnicos podem ser desativados");
        }
        usuario.setAtivo(false);
        return mapper.toResponse(usuarios.saveAndFlush(usuario));
    }

    private void validar(UsuarioRequest entrada, Long idAtual) {
        String email = TextoMapper.minusculo(entrada.email());
        if (usuarios.existsByEmailIgnoreCaseAndIdNot(email, idAtual == null ? 0L : idAtual)) {
            throw new RegraNegocioException("Email já cadastrado");
        }
        if (entrada.tipo() == TipoUsuario.TECNICO && entrada.setorId() == null) {
            throw new RegraNegocioException("Técnico deve pertencer a um setor");
        }
    }

    private Setor setorInformado(UsuarioRequest entrada) {
        return entrada.setorId() == null ? null : setores.obter(entrada.setorId());
    }
}
