package br.com.pontedobem.config;

import br.com.pontedobem.entity.Usuario;
import br.com.pontedobem.enums.PerfilUsuario;
import br.com.pontedobem.repository.UsuarioRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

@Component
public class AdminInitializer implements ApplicationRunner {

    private final UsuarioRepository usuarioRepository;
    private final PasswordEncoder passwordEncoder;
    private final String nome;
    private final String email;
    private final String senha;

    public AdminInitializer(
            UsuarioRepository usuarioRepository,
            PasswordEncoder passwordEncoder,
            @Value("${app.admin.nome:Administrador}") String nome,
            @Value("${app.admin.email:}") String email,
            @Value("${app.admin.password:}") String senha
    ) {
        this.usuarioRepository = usuarioRepository;
        this.passwordEncoder = passwordEncoder;
        this.nome = nome;
        this.email = email;
        this.senha = senha;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (email.isBlank() || senha.length() < 8) {
            return;
        }
        if (usuarioRepository.existsByPerfil(PerfilUsuario.ADMIN)
                || usuarioRepository.existsByEmail(email)) {
            return;
        }

        Usuario admin = new Usuario(nome, email, passwordEncoder.encode(senha));
        admin.setPerfil(PerfilUsuario.ADMIN);
        usuarioRepository.save(admin);
    }
}
