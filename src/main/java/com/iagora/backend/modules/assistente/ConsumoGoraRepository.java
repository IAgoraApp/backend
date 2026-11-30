package com.iagora.backend.modules.assistente;

import java.time.LocalDate;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

interface ConsumoGoraRepository extends JpaRepository<ConsumoGora, Long> {
  Optional<ConsumoGora> findByUsuarioIdAndMes(Integer usuarioId, LocalDate mes);
}
