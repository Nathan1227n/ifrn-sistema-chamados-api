package br.edu.ifrn.chamados.usuario.service;

import br.edu.ifrn.chamados.usuario.model.TipoUsuario;
import br.edu.ifrn.chamados.usuario.model.Usuario;
import br.edu.ifrn.chamados.usuario.repository.UsuarioRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import java.util.Optional;
import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class UsuarioDetailsServiceTest {
    @Mock UsuarioRepository usuarios;
    @InjectMocks UsuarioDetailsService service;

    @Test
    void carregaUsuarioPeloEmailComRoleDoTipo() {
        Usuario usuario = new Usuario();
        usuario.setEmail("admin@ifrn.edu.br");
        usuario.setSenha("$2a$10$hash");
        usuario.setTipo(TipoUsuario.ADMIN);
        when(usuarios.findByEmailIgnoreCase("ADMIN@ifrn.edu.br")).thenReturn(Optional.of(usuario));

        UserDetails detalhes = service.loadUserByUsername("ADMIN@ifrn.edu.br");

        assertThat(detalhes.getUsername()).isEqualTo("admin@ifrn.edu.br");
        assertThat(detalhes.getPassword()).isEqualTo("$2a$10$hash");
        assertThat(detalhes.getAuthorities()).extracting(GrantedAuthority::getAuthority)
                .containsExactly("ROLE_ADMIN");
        assertThat(detalhes.isEnabled()).isTrue();
    }

    @Test
    void usuarioInativoFicaDesabilitado() {
        Usuario usuario = new Usuario();
        usuario.setTipo(TipoUsuario.TECNICO);
        usuario.setAtivo(false);
        when(usuarios.findByEmailIgnoreCase("tec@ifrn.edu.br")).thenReturn(Optional.of(usuario));

        assertThat(service.loadUserByUsername("tec@ifrn.edu.br").isEnabled()).isFalse();
    }

    @Test
    void emailInexistenteLancaUsernameNotFound() {
        when(usuarios.findByEmailIgnoreCase("x@ifrn.edu.br")).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.loadUserByUsername("x@ifrn.edu.br"))
                .isInstanceOf(UsernameNotFoundException.class);
    }
}
