package br.edu.ifrn.chamados.auth.controller;

import br.edu.ifrn.chamados.auth.dto.LoginRequest;
import br.edu.ifrn.chamados.auth.dto.RegistrarRequest;
import br.edu.ifrn.chamados.auth.dto.TokenResponse;
import br.edu.ifrn.chamados.auth.service.AuthService;
import br.edu.ifrn.chamados.usuario.dto.UsuarioResponse;
import jakarta.validation.Valid;
import java.net.URI;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Os dois únicos endpoints públicos da API ({@code /auth/**} na {@code SecurityConfig}). */
@RestController
@RequestMapping("/auth")
@RequiredArgsConstructor
public class AuthController {
    private final AuthService authService;

    @PostMapping("/registrar")
    public ResponseEntity<UsuarioResponse> registrar(@RequestBody @Valid RegistrarRequest entrada) {
        UsuarioResponse resposta = authService.registrar(entrada);
        return ResponseEntity.created(URI.create("/usuarios/" + resposta.id())).body(resposta);
    }

    @PostMapping("/login")
    public TokenResponse login(@RequestBody @Valid LoginRequest entrada) {
        return authService.login(entrada);
    }
}
