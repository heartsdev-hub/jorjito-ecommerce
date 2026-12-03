package com.cibermax.ecommerce.security.jwt;

import org.springframework.core.convert.converter.Converter;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Component;

import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

@Component
public class JwtAuthenticationConverter implements Converter<Jwt, AbstractAuthenticationToken> {

    @Override
    public AbstractAuthenticationToken convert(Jwt jwt) {
        Set<SimpleGrantedAuthority> authorities = new LinkedHashSet<>();
        addAuthorities(authorities, jwt.getClaimAsStringList("roles"), "ROLE_");
        addAuthorities(authorities, jwt.getClaimAsStringList("permissions"), "");
        return new JwtAuthenticationToken(jwt, authorities, jwt.getSubject());
    }

    private void addAuthorities(
            Set<SimpleGrantedAuthority> authorities,
            List<String> values,
            String prefix
    ) {
        if (values == null) {
            return;
        }
        values.stream()
                .filter(value -> value != null && !value.isBlank())
                .map(value -> new SimpleGrantedAuthority(prefix + value))
                .forEach(authorities::add);
    }
}
