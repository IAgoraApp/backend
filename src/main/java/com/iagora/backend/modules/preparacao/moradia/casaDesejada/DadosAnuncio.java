package com.iagora.backend.modules.preparacao.moradia.casaDesejada;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;

public record DadosAnuncio(
    @Size(max=2048) String link, @Size(max=2048) String foto,
    @Size(max=300) String localizacao, @DecimalMin("0.01") @Digits(integer=8, fraction=2) BigDecimal area,
    @Min(0) @Max(999) Integer quartos,
    @DecimalMin("0") @Digits(integer=10, fraction=2) BigDecimal condominio,
    @DecimalMin("0") @Digits(integer=10, fraction=2) BigDecimal iptu,
    @Size(max=800) String caracteristicas, @Size(max=800) String pros, @Size(max=800) String contras,
    @Size(max=60) String visita,
    @Pattern(regexp="de-olho|contato|visita|proposta|descartado|fechado") String etapa,
    boolean contratoFechado, boolean compartilharGora,
    @Size(max=8) java.util.Map<@Size(max=30) String, @Size(max=2048) String> extraidos,
    @Size(max=8) java.util.List<@Size(max=30) String> corrigidos
) {}
