package com.iagora.backend.modules.comercial.assinatura;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AssinaturaRepository extends JpaRepository<Assinatura, Integer> {
    List<Assinatura> findByUser_IdOrderByIdDesc(Integer userId);
    Optional<Assinatura> findFirstByUser_IdAndStatusInOrderByIdDesc(Integer userId, List<String> status);
    Optional<Assinatura> findFirstByUser_IdAndUser_TipoAndStatusAndPlano_PrecoGreaterThanOrderByIdDesc(
        Integer userId, Integer tipo, String status, BigDecimal preco);
    List<Assinatura> findByUser_TipoAndStatusAndPlano_CodigoComercialAndProximaCobrancaAfter(
        Integer tipo, String status, String codigo, java.time.LocalDateTime agora);
    boolean existsByUser_IdAndUser_TipoAndStatusAndPlano_CodigoComercialAndProximaCobrancaAfter(
        Integer userId, Integer tipo, String status, String codigo, java.time.LocalDateTime agora);
}
