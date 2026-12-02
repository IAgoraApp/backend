package com.iagora.backend.modules.assistente;

import com.iagora.backend.exception.RegraNegocioException;
import com.iagora.backend.modules.comercial.assinatura.AssinaturaService;
import com.iagora.backend.modules.identidade.autenticacao.User;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import jakarta.transaction.Transactional;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

@Service
class FranquiaGora {
  private final ConsumoGoraRepository consumos;
  private final AssinaturaService assinaturas;
  private final EntityManager entidades;

  FranquiaGora(ConsumoGoraRepository consumos, AssinaturaService assinaturas, EntityManager entidades) {
    this.consumos = consumos;
    this.assinaturas = assinaturas;
    this.entidades = entidades;
  }

  private static final int LIMITE_TESTE = 50;

  // A null cycle identifies a request reserved against the one-time trial.
  record Reserva(int usuarioId, LocalDate mes) {}

  public boolean temAcesso(int usuarioId) {
    var conta = entidades.find(User.class, usuarioId);
    return conta != null && (conta.testeGoraValido(Instant.now())
        || assinaturas.cicloGora(usuarioId, LocalDateTime.now()).isPresent());
  }

  @Transactional
  public Reserva reservar(int usuarioId) {
    var conta = entidades.find(User.class, usuarioId, LockModeType.PESSIMISTIC_WRITE);
    var ciclo = assinaturas.cicloGora(usuarioId, LocalDateTime.now());
    if (ciclo.isEmpty()) {
      if (conta == null || !conta.testeGoraValido(Instant.now())) {
        throw new RegraNegocioException("O acesso inicial à Gora expirou.", HttpStatus.FORBIDDEN);
      }
      if (conta.usosTesteGora() >= LIMITE_TESTE) {
        throw new RegraNegocioException("Você usou as 50 solicitações do acesso inicial.", HttpStatus.TOO_MANY_REQUESTS);
      }
      conta.reservarUsoTesteGora();
      return new Reserva(usuarioId, null);
    }
    int limite = ciclo.get().limite();
    LocalDate mes = ciclo.get().inicio();
    var consumo = consumos.findByUsuarioIdAndMes(usuarioId, mes)
      .orElseGet(() -> new ConsumoGora(usuarioId, mes));
    if (consumo.solicitacoes() >= limite) {
      throw new RegraNegocioException("Você usou as " + limite + " solicitações da Gora neste ciclo.",
        HttpStatus.TOO_MANY_REQUESTS);
    }
    consumo.reservar();
    consumos.save(consumo);
    return new Reserva(usuarioId, mes);
  }

  @Transactional
  public void liberar(Reserva reserva) {
    var conta = entidades.find(User.class, reserva.usuarioId(), LockModeType.PESSIMISTIC_WRITE);
    if (reserva.mes() == null) {
      if (conta != null) conta.liberarUsoTesteGora();
    } else {
      consumos.findByUsuarioIdAndMes(reserva.usuarioId(), reserva.mes()).ifPresent(ConsumoGora::liberar);
    }
  }
}
