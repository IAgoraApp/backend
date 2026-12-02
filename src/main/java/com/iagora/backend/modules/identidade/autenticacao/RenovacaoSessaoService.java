package com.iagora.backend.modules.identidade.autenticacao;

import com.iagora.backend.exception.RegraNegocioException;
import com.iagora.backend.security.JwtService;
import jakarta.transaction.Transactional;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Instant;
import java.util.Base64;
import java.util.HexFormat;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

@Service
public class RenovacaoSessaoService {
  private final RenovacaoSessaoRepository sessoes;
  private final UserRepository usuarios;
  private final AuthService auth;
  private final JwtService jwt;
  private final SecureRandom random = new SecureRandom();

  RenovacaoSessaoService(RenovacaoSessaoRepository sessoes, UserRepository usuarios,
      AuthService auth, JwtService jwt) {
    this.sessoes = sessoes;
    this.usuarios = usuarios;
    this.auth = auth;
    this.jwt = jwt;
  }

  @Transactional
  public LoginResponse abrir(LoginResponse resposta) {
    if (resposta.token() == null) return resposta;
    User usuario = usuarios.findById(resposta.id()).orElseThrow(this::invalida);
    Instant agora = Instant.now();
    sessoes.limparExpiradas(usuario.getId(), agora);
    return resposta.comRenovacao(criar(usuario));
  }

  @Transactional
  public LoginResponse renovar(String segredo) {
    var anterior = sessoes.bloquear(hash(segredo)).orElseThrow(this::invalida);
    if ((anterior.expiraEm != null && !anterior.expiraEm.isAfter(Instant.now()))
        || !MessageDigest.isEqual(anterior.vinculo.getBytes(StandardCharsets.US_ASCII),
          jwt.vinculoSessao(anterior.usuario).getBytes(StandardCharsets.US_ASCII))) throw invalida();
    var resposta = auth.iniciarSessao(anterior.usuario);
    sessoes.delete(anterior);
    return resposta.comRenovacao(criar(anterior.usuario));
  }

  @Transactional
  public void revogar(String segredo) {
    sessoes.bloquear(hash(segredo)).ifPresent(sessoes::delete);
  }

  private String criar(User usuario) {
    byte[] bytes = new byte[32];
    random.nextBytes(bytes);
    String segredo = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    RenovacaoSessao registro = new RenovacaoSessao();
    registro.hash = hash(segredo);
    registro.usuario = usuario;
    registro.vinculo = jwt.vinculoSessao(usuario);
    sessoes.save(registro);
    return segredo;
  }

  private String hash(String segredo) {
    if (segredo == null || !segredo.matches("[A-Za-z0-9_-]{43}")) throw invalida();
    try {
      return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
          .digest(segredo.getBytes(StandardCharsets.US_ASCII)));
    } catch (NoSuchAlgorithmException ex) {
      throw new IllegalStateException(ex);
    }
  }

  private RegraNegocioException invalida() {
    return new RegraNegocioException("Sessão expirada. Entre novamente.", HttpStatus.UNAUTHORIZED);
  }
}
