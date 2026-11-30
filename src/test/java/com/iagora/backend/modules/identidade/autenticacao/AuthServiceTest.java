package com.iagora.backend.modules.identidade.autenticacao;

import com.iagora.backend.modules.casa.casa.CasaService;
import com.iagora.backend.modules.casa.cozinha.receita.ReceitaService;
import com.iagora.backend.modules.identidade.perfil.PerfilService;
import com.iagora.backend.modules.identidade.perfil.PerfilResponse;
import com.iagora.backend.modules.identidade.resetSenha.EmailService;
import com.iagora.backend.modules.identidade.resetSenha.TokenResetService;
import com.iagora.backend.security.JwtService;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.env.MockEnvironment;
import org.springframework.test.util.ReflectionTestUtils;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class AuthServiceTest {

  private UserRepository userRepository;
  private PerfilService perfilService;
  private CasaService casaService;
  private AuthService authService;
  private MockEnvironment ambiente;
  private JwtService jwtService;

  @BeforeEach
  void configurar() {
    userRepository = mock(UserRepository.class);
    perfilService = mock(PerfilService.class);
    casaService = mock(CasaService.class);
    ambiente = new MockEnvironment();
    jwtService = mock(JwtService.class);
    authService = new AuthService(userRepository, jwtService,
      mock(TokenResetService.class), mock(EmailService.class), perfilService, casaService, mock(ReceitaService.class), mock(com.iagora.backend.modules.marketplace.perfilEmpresa.PerfilEmpresaRepository.class),
      mock(org.springframework.context.ApplicationEventPublisher.class), ambiente);
  }

  @Test
  void cadastrarUsuarioComumCriaPerfilECasa() {
    User user = new User("user@example.com", "hash", 1);
    when(userRepository.save(any(User.class))).thenReturn(user);

    authService.cadastrar(new CadastroRequest("user@example.com", "senha-teste", 1));

    verify(perfilService).criar(user);
    verify(casaService).criar(user);
  }

  @Test
  void cadastrarOutroTipoNaoCriaCasa() {
    when(userRepository.save(any(User.class))).thenReturn(new User("empresa@example.com", "hash", 2));

    authService.cadastrar(new CadastroRequest("empresa@example.com", "senha-teste", 2));

    verifyNoInteractions(perfilService, casaService, mock(ReceitaService.class));
  }

  @Test
  void cadastroPessoalNoEstandeAbreSessaoComEscolhaDeMoradiaPendente() {
    ambiente.setActiveProfiles("demo");
    ambiente.setProperty("IAGORA_DEMO_ENABLED", "true");
    ambiente.setProperty("server.address", "127.0.0.1");
    User usuario = new User("visitante@example.com", "hash", 1);
    ReflectionTestUtils.setField(usuario, "id", 9);
    when(userRepository.save(any(User.class))).thenReturn(usuario);
    when(perfilService.buscarPorUserId(9)).thenReturn(
      new PerfilResponse(4, 9, null, "Visitante", null, 1, true));
    when(jwtService.gerarToken(usuario)).thenReturn("token-do-estande");

    var resposta = authService.cadastrar(new CadastroRequest("visitante@example.com", "senha-teste", 1));

    assertEquals("token-do-estande", resposta.token());
    assertTrue(resposta.cadastroPendente());
    assertTrue(usuario.emailConfirmado());
  }

  @Test
  void cadastroForaDoLoopbackContinuaAguardandoConfirmacao() {
    ambiente.setActiveProfiles("demo");
    ambiente.setProperty("IAGORA_DEMO_ENABLED", "true");
    ambiente.setProperty("server.address", "0.0.0.0");
    when(userRepository.save(any(User.class))).thenReturn(new User("visitante@example.com", "hash", 1));

    var resposta = authService.cadastrar(new CadastroRequest("visitante@example.com", "senha-teste", 1));

    assertNull(resposta.token());
    assertTrue(resposta.cadastroPendente());
    verifyNoInteractions(jwtService);
  }

  @Test
  void apagarUsuarioRemoveCasasAntesDoUsuario() {
    User user = new User("user@example.com", "hash", 1);
    when(userRepository.findById(1)).thenReturn(Optional.of(user));

    authService.apagarUsuario(1);

    var ordem = inOrder(casaService, perfilService, userRepository);
    ordem.verify(casaService).apagarPorUserId(1);
    ordem.verify(perfilService).apagarPorUserId(1);
    ordem.verify(userRepository).delete(user);
  }
}
