package com.iagora.backend.security;

import com.iagora.backend.modules.identidade.autenticacao.User;
import com.iagora.backend.modules.identidade.autenticacao.UserRepository;
import com.nimbusds.jose.jwk.source.ImmutableSecret;
import java.time.Instant;
import java.util.Base64;
import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.core.OAuth2TokenValidatorResult;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.stereotype.Service;

@Service
public class JwtService {

  @Value("${jwt.secret}")
  private String secret;

  @Value("${jwt.expiration}")
  private long expiration;

  private final UserRepository usuarios;

  public JwtService(UserRepository usuarios) {
    this.usuarios = usuarios;
  }

  private SecretKey getChave() {
    byte[] bytes = Base64.getDecoder().decode(secret);

    return new SecretKeySpec(bytes, "HmacSHA256");
  }

  private JwtEncoder getEncoder() {
    return new NimbusJwtEncoder(new ImmutableSecret<>(getChave()));
  }

  public String gerarToken(User usuario) {
    if (!usuario.emailConfirmado()) throw new IllegalArgumentException("Conta com e-mail pendente");
    Instant agora = Instant.now();

    JwtClaimsSet claims = JwtClaimsSet.builder()
      .subject(usuario.getId().toString())
      .claim("email_verificacao", usuario.getEmailVerificacaoId())
      .issuedAt(agora)
      .expiresAt(agora.plusMillis(expiration))
      .build();

    JwsHeader header = JwsHeader.with(MacAlgorithm.HS256).build();

    return getEncoder()
      .encode(JwtEncoderParameters.from(header, claims))
      .getTokenValue();
  }

  @Bean
  public JwtDecoder jwtDecoder() {
    var decoder = NimbusJwtDecoder.withSecretKey(getChave())
      .macAlgorithm(MacAlgorithm.HS256)
      .build();
    decoder.setJwtValidator(new DelegatingOAuth2TokenValidator<>(
      JwtValidators.createDefault(), this::validarConta
    ));
    return decoder;
  }

  private OAuth2TokenValidatorResult validarConta(Jwt jwt) {
    String verificacao = jwt.getClaimAsString("email_verificacao");
    String sujeito = jwt.getSubject();
    if (verificacao != null && verificacao.length() == 36 && sujeito != null
        && sujeito.matches("[1-9][0-9]{0,9}")) {
      long id = Long.parseLong(sujeito);
      if (id <= Integer.MAX_VALUE && usuarios.existsByIdAndEmailVerificacaoId((int) id, verificacao)) {
        return OAuth2TokenValidatorResult.success();
      }
    }
    return OAuth2TokenValidatorResult.failure(new OAuth2Error("invalid_token"));
  }
}
