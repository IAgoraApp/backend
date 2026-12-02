
package com.iagora.backend.modules.identidade.perfil;

import com.iagora.backend.modules.identidade.autenticacao.User;
import jakarta.persistence.*;
import java.time.LocalDate;
import java.time.Period;
import java.time.ZoneId;

@Entity
@Table(name = "perfil", uniqueConstraints = @UniqueConstraint(name = "uk_perfil_cpf", columnNames = "cpf"))
public class Perfil {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false, unique = true)
    private User user;

    @Column(name = "endereco_id")
    private Integer enderecoId;

    @Column(nullable = false, length = 150)
    private String nome;

    @Column(length = 11)
    private String cpf;

    @Column(name = "data_nascimento")
    private LocalDate dataNascimento;

    @Column(length = 500)
    private String foto;

    @Column(nullable = false)
    private Integer tipo;

    @Column(name = "onboarding_concluido")
    private Boolean onboardingConcluido;

    @Column(name = "progresso_guia_gora", columnDefinition = "text")
    private String progressoGuiaGora;

    public String getProgressoGuiaGora() { return progressoGuiaGora; }
    public void setProgressoGuiaGora(String valor) { progressoGuiaGora = valor; }

    public Perfil() {}

    public Perfil(User user, String nome, Integer tipo) {
        this.user = user;
        this.nome = nome;
        this.tipo = tipo;
    }

    public Integer getId() {
        return id;
    }

    public User getUser() {
        return user;
    }

    public void setUser(User user) {
        this.user = user;
    }

    public Integer getEnderecoId() {
        return enderecoId;
    }

    public void setEnderecoId(Integer enderecoId) {
        this.enderecoId = enderecoId;
    }

    public String getNome() {
        return nome;
    }

    public void setNome(String nome) {
        this.nome = nome;
    }

    public boolean dadosPessoaisCompletos() {
        return cpf != null && dataNascimento != null;
    }

    public LocalDate getDataNascimento() {
        return dataNascimento;
    }

    public Integer getIdade() {
        return dataNascimento == null ? null :
            Period.between(dataNascimento, LocalDate.now(ZoneId.of("America/Sao_Paulo"))).getYears();
    }

    public void definirDadosPessoais(String nomeCompleto, String cpf, LocalDate dataNascimento) {
        this.nome = nomeCompleto;
        this.cpf = cpf;
        this.dataNascimento = dataNascimento;
    }

    public String getFoto() {
        return foto;
    }

    public void setFoto(String foto) {
        this.foto = foto;
    }

    public boolean onboardingPendente() {
        return Boolean.FALSE.equals(onboardingConcluido);
    }

    public void definirOnboardingConcluido(boolean concluido) {
        onboardingConcluido = concluido;
    }

    public Integer getTipo() {
        return tipo;
    }

    public void setTipo(Integer tipo) {
        this.tipo = tipo;
    }
}
