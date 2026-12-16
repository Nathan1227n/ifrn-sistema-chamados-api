package br.edu.ifrn.chamados.usuario.repository;

import br.edu.ifrn.chamados.usuario.model.Usuario;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

public interface UsuarioRepository extends JpaRepository<Usuario, Long>, JpaSpecificationExecutor<Usuario> {
    boolean existsByEmailIgnoreCaseAndIdNot(String email, Long id);
    boolean existsBySetorId(Long setorId);

    /**
     * Usado na autenticação. Traz o setor junto porque ele é LAZY e, com open-in-view=false,
     * o usuário fica desligado da sessão depois da consulta (evita LazyInitializationException).
     */
    @EntityGraph(attributePaths = "setor")
    Optional<Usuario> findByEmailIgnoreCase(String email);
}
