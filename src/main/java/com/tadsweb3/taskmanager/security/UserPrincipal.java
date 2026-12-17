package com.tadsweb3.taskmanager.security;

import java.util.Collection;
import java.util.List;

import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import com.tadsweb3.taskmanager.entity.User;

/**
 * O usuário autenticado como o Spring Security o enxerga. Guarda o id para que os controllers saibam QUEM está
 * chamando (o dono das tarefas) sem nova consulta ao banco: ele chega pelo @AuthenticationPrincipal.
 *
 * O papel vira a autoridade "ROLE_USER" ou "ROLE_ADMIN" (o prefixo ROLE_ é a convenção do hasRole).
 *
 * Há dois jeitos de criá-lo: a partir do usuário do banco (no login) e a partir das claims do token (em cada requisição
 * depois do login, sem consultar o banco).
 */
public class UserPrincipal implements UserDetails {

    private final Long id;
    private final String email;
    private final String password;
    private final String role;
    private final List<GrantedAuthority> authorities;

    // No login: vem do banco, com o hash da senha, que o Spring Security usa para conferir a senha enviada
    public UserPrincipal(User user) {
        this(user.getId(), user.getEmail(), user.getPassword(), user.getRole().name());
    }

    // Em cada requisição com token: vem das claims (uid, sub, role). Não há senha: o token já provou quem é
    public UserPrincipal(Long id, String email, String role) {
        this(id, email, null, role);
    }

    private UserPrincipal(Long id, String email, String password, String role) {
        this.id = id;
        this.email = email;
        this.password = password;
        this.role = role;
        this.authorities = List.of(new SimpleGrantedAuthority("ROLE_" + role));
    }

    public Long getId() {
        return id;
    }

    // "USER" ou "ADMIN" (sem o prefixo ROLE_): é o que vai para a claim "role" do token
    public String getRole() {
        return role;
    }

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return authorities;
    }

    @Override
    public String getPassword() {
        return password;
    }

    // O "username" do Spring Security é o e-mail
    @Override
    public String getUsername() {
        return email;
    }
}
