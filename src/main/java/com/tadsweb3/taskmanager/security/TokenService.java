package com.tadsweb3.taskmanager.security;

import java.time.Instant;
import java.time.temporal.ChronoUnit;

import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Service;

import com.tadsweb3.taskmanager.dto.TokenResponse;

/** Emite o token depois que o login deu certo. */
@Service
public class TokenService {

    private final JwtEncoder encoder;
    private final JwtProperties props;

    public TokenService(JwtEncoder encoder, JwtProperties props) {
        this.encoder = encoder;
        this.props = props;
    }

    public TokenResponse emitir(UserPrincipal usuario) {
        Instant agora = Instant.now();

        // As "claims" são o conteúdo do token. As de nome padrão: iss (quem emitiu), sub (de quem é), iat (quando),
        // exp (quando vence). As nossas: uid (id do usuário) e role (papel). NUNCA coloque a senha aqui:
        // o conteúdo do token é legível por qualquer um (só a assinatura impede alterá-lo).
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer("taskmanager")
                .subject(usuario.getUsername())
                .issuedAt(agora)
                .expiresAt(agora.plus(props.expirationMinutes(), ChronoUnit.MINUTES))
                .claim("uid", usuario.getId())
                .claim("role", usuario.getRole())
                .build();

        // O cabeçalho precisa dizer HS256; sem isso o encoder tenta RS256 (chave pública/privada) e falha
        JwsHeader cabecalho = JwsHeader.with(MacAlgorithm.HS256).build();

        String token = encoder.encode(JwtEncoderParameters.from(cabecalho, claims)).getTokenValue();
        return new TokenResponse(token, "Bearer", props.expirationMinutes() * 60);
    }
}
