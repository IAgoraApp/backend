package com.iagora.backend.modules.comercial.planoAssinatura;

import jakarta.persistence.*;
import java.math.BigDecimal;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import tools.jackson.databind.JsonNode;

@Entity
@Table(name = "plano_assinatura")
public class PlanoAssinatura {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @Column(name = "nome", nullable = false, unique = true, length = 100)
    private String nome;

    @Column(name = "descricao", columnDefinition = "text")
    private String descricao;

    @Column(name = "preco", nullable = false, precision = 10, scale = 2)
    private BigDecimal preco;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "beneficios")
    private JsonNode beneficios;

    @Column(name = "periodicidade", length = 40)
    private String periodicidade;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "funcionalidades")
    private JsonNode funcionalidades;

    @Column(name = "ativo", nullable = false)
    private Boolean ativo = true;

    @Column(name = "codigo_comercial", unique = true, length = 32)
    private String codigoComercial;

    public String getCodigoComercial() { return codigoComercial; }
    public void setCodigoComercial(String codigoComercial) { this.codigoComercial = codigoComercial; }

    public PlanoAssinatura() {}

    public Integer getId() {
        return id;
    }

    public String getNome() {
        return nome;
    }

    public void setNome(String nome) {
        this.nome = nome;
    }

    public String getDescricao() {
        return descricao;
    }

    public void setDescricao(String descricao) {
        this.descricao = descricao;
    }

    public BigDecimal getPreco() {
        return preco;
    }

    public void setPreco(BigDecimal preco) {
        this.preco = preco;
    }

    public JsonNode getBeneficios() {
        return beneficios;
    }

    public void setBeneficios(JsonNode beneficios) {
        this.beneficios = beneficios;
    }

    public String getPeriodicidade() { return periodicidade; }
    public void setPeriodicidade(String periodicidade) { this.periodicidade = periodicidade; }
    public JsonNode getFuncionalidades() { return funcionalidades; }
    public void setFuncionalidades(JsonNode funcionalidades) { this.funcionalidades = funcionalidades; }

    public Boolean getAtivo() {
        return ativo;
    }

    public void setAtivo(Boolean ativo) {
        this.ativo = ativo;
    }
}
