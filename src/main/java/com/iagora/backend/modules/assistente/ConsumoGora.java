package com.iagora.backend.modules.assistente;

import jakarta.persistence.*;
import java.time.LocalDate;

@Entity
@Table(name = "consumo_gora", uniqueConstraints = @UniqueConstraint(columnNames = {"usuario_id", "mes"}))
class ConsumoGora {
  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @Column(name = "usuario_id", nullable = false)
  private Integer usuarioId;

  @Column(nullable = false)
  private LocalDate mes;

  @Column(nullable = false)
  private int solicitacoes;

  protected ConsumoGora() {}

  ConsumoGora(int usuarioId, LocalDate mes) {
    this.usuarioId = usuarioId;
    this.mes = mes;
  }

  int solicitacoes() { return solicitacoes; }
  void reservar() { solicitacoes++; }
  void liberar() { solicitacoes--; }
}
