package com.example.MedTech.service;

import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

import com.example.MedTech.model.Usuario;
import com.example.MedTech.repository.UsuarioRepository;

@Service
public class CustomUserDetailsService implements UserDetailsService {

    private final UsuarioRepository usuarioRepository;

    public CustomUserDetailsService(UsuarioRepository usuarioRepository) {
        this.usuarioRepository = usuarioRepository;
    }

    @Override
    public UserDetails loadUserByUsername(String email)
            throws UsernameNotFoundException {

        Usuario usuario = usuarioRepository.findByEmail(email.trim().toLowerCase(java.util.Locale.ROOT))
                .orElseThrow(() -> new UsernameNotFoundException(
                        "Usuário não encontrado"));

        if (usuario.getTipoUsuario() == null) {
            throw new UsernameNotFoundException("Conta ainda não habilitada.");
        }
        String papel = usuario.getTipoUsuario().name();

        return User.withUsername(usuario.getEmail())
                .password(usuario.getSenha())
                .roles(papel)
                .build();
    }
}
