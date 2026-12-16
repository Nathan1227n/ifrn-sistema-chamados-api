package br.edu.ifrn.chamados.usuario.repository;

import br.edu.ifrn.chamados.usuario.model.Usuario;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

public interface UsuarioRepository extends JpaRepository<Usuario, Long>, JpaSpecificationExecutor<Usuario> {
    boolean existsByEmailIgnoreCaseAndIdNot(String email, Long id);
    boolean existsBySetorId(Long setorId);

    /** Traz o setor junto: ele é LAZY e, com open-in-view=false, seria lido fora da sessão. */
    @EntityGraph(attributePaths = "setor")
    Optional<Usuario> findByEmailIgnoreCase(String email);
}
