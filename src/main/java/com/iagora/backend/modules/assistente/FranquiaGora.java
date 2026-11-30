package com.iagora.backend.modules.assistente;

import com.iagora.backend.exception.RegraNegocioException;
import com.iagora.backend.modules.comercial.assinatura.AssinaturaService;
import com.iagora.backend.modules.identidade.autenticacao.User;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import jakarta.transaction.Transactional;
import java.time.LocalDate;
import java.time.ZoneId;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

@Service
class FranquiaGora {
  private static final ZoneId FUSO = ZoneId.of("America/Sao_Paulo");
  private final ConsumoGoraRepository consumos;
  private final AssinaturaService assinaturas;
  private final EntityManager entidades;

  FranquiaGora(ConsumoGoraRepository consumos, AssinaturaService assinaturas, EntityManager entidades) {
    this.consumos = consumos;
    this.assinaturas = assinaturas;
    this.entidades = entidades;
  }

  record Reserva(int usuarioId, LocalDate mes) {}

  @Transactional
  public Reserva reservar(int usuarioId) {
    entidades.find(User.class, usuarioId, LockModeType.PESSIMISTIC_WRITE);
    int limite = assinaturas.limiteGora(usuarioId);
    if (limite == 0) {
      throw new RegraNegocioException("O GORA requer uma assinatura paga e ativa.", HttpStatus.FORBIDDEN);
    }
    LocalDate mes = LocalDate.now(FUSO).withDayOfMonth(1);
    var consumo = consumos.findByUsuarioIdAndMes(usuarioId, mes)
      .orElseGet(() -> new ConsumoGora(usuarioId, mes));
    if (consumo.solicitacoes() >= limite) {
      throw new RegraNegocioException("Você usou as " + limite + " solicitações do GORA deste mês.",
        HttpStatus.TOO_MANY_REQUESTS);
    }
    consumo.reservar();
    consumos.save(consumo);
    return new Reserva(usuarioId, mes);
  }

  @Transactional
  public void liberar(Reserva reserva) {
    entidades.find(User.class, reserva.usuarioId(), LockModeType.PESSIMISTIC_WRITE);
    consumos.findByUsuarioIdAndMes(reserva.usuarioId(), reserva.mes()).ifPresent(ConsumoGora::liberar);
  }
}
