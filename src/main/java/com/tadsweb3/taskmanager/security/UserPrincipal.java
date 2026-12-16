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
 */
public class UserPrincipal implements UserDetails {

    private final Long id;
    private final String email;
    private final String password;
    private final List<GrantedAuthority> authorities;

    public UserPrincipal(User user) {
        this.id = user.getId();
        this.email = user.getEmail();
        this.password = user.getPassword();
        this.authorities = List.of(new SimpleGrantedAuthority("ROLE_" + user.getRole().name()));
    }

    public Long getId() {
        return id;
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
