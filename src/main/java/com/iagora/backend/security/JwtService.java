package com.iagora.backend.security;

import com.iagora.backend.modules.identidade.autenticacao.User;
import com.iagora.backend.modules.identidade.autenticacao.UserRepository;
import com.nimbusds.jose.jwk.source.ImmutableSecret;
import java.time.Instant;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.util.Base64;
import javax.crypto.Mac;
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
    Instant agora = Instant.now();

    JwtClaimsSet claims = JwtClaimsSet.builder()
      .subject(usuario.getId().toString())
      .claim("sessao_conta", vinculoSessao(usuario))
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
    String sessao = jwt.getClaimAsString("sessao_conta");
    String verificacao = jwt.getClaimAsString("email_verificacao");
    String sujeito = jwt.getSubject();
    if (sujeito != null && sujeito.matches("[1-9][0-9]{0,9}")) {
      long id = Long.parseLong(sujeito);
      if (id <= Integer.MAX_VALUE && sessaoValida((int) id, sessao, verificacao)) {
        return OAuth2TokenValidatorResult.success();
      }
    }
    return OAuth2TokenValidatorResult.failure(new OAuth2Error("invalid_token"));
  }

  private boolean sessaoValida(int id, String sessao, String verificacao) {
    if (sessao == null) {
      return verificacao != null && verificacao.length() == 36
        && usuarios.existsByIdAndEmailVerificacaoId(id, verificacao);
    }
    return sessao.length() == 43 && usuarios.findById(id)
      .map(usuario -> MessageDigest.isEqual(sessao.getBytes(StandardCharsets.US_ASCII),
        vinculoSessao(usuario).getBytes(StandardCharsets.US_ASCII)))
      .orElse(false);
  }

  private String vinculoSessao(User usuario) {
    try {
      Mac mac = Mac.getInstance("HmacSHA256");
      mac.init(getChave());
      String credenciais = "iagora:sessao:v1\n" + usuario.getId() + "\n"
        + usuario.getEmail() + "\n" + usuario.getSenha() + "\n"
        + usuario.getEmailVerificacaoId();
      return Base64.getUrlEncoder().withoutPadding()
        .encodeToString(mac.doFinal(credenciais.getBytes(StandardCharsets.UTF_8)));
    } catch (GeneralSecurityException falha) {
      throw new IllegalStateException("Não foi possível vincular a sessão à conta.", falha);
    }
  }
}
