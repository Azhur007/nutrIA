package br.umc.nutria.auth;

import br.umc.nutria.usuario.Perfil;
import java.io.Serializable;
import java.util.List;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;

public record UsuarioAutenticado(int id, String nome, String email, Perfil perfil) implements Serializable {

    public List<GrantedAuthority> autoridades() {
        return List.of(new SimpleGrantedAuthority("ROLE_" + perfil.name()));
    }
}
