package com.iagora.backend.modules.identidade.autenticacao;
import jakarta.persistence.*;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.UUID;

@Entity 
@Table (name= "users")
public class User {
    @Id 
    @GeneratedValue (strategy = GenerationType.IDENTITY)
    private Integer id;

    @Column (nullable = false, unique = true)
    private String email;

    @Column (nullable = false)
    private String senha;

    @Column (nullable = false)
    private Integer tipo;

    @Column(name = "google_subject", unique = true)
    private String googleSubject;

    @Column(name = "email_verificacao_id", length = 36)
    private String emailVerificacaoId;

    @Column(name = "confirmacao_email_hash", unique = true, length = 64)
    private String confirmacaoEmailHash;

    @Column(name = "confirmacao_email_expira_em")
    private Instant confirmacaoEmailExpiraEm;

    @Column(name = "inicio_teste_gora")
    private Instant inicioTesteGora;

    @Column(name = "usos_teste_gora")
    private Integer usosTesteGora;

    public void iniciarTesteGora(Instant agora) {
        if (inicioTesteGora == null) inicioTesteGora = agora;
    }

    public boolean testeGoraValido(Instant agora) {
        return inicioTesteGora != null && agora.isBefore(inicioTesteGora.plus(30, ChronoUnit.DAYS));
    }

    public int usosTesteGora() {
        return usosTesteGora == null ? 0 : usosTesteGora;
    }

    public void reservarUsoTesteGora() {
        usosTesteGora = usosTesteGora() + 1;
    }

    public void liberarUsoTesteGora() {
        usosTesteGora = Math.max(0, usosTesteGora() - 1);
    }

    public User() {}

    public User(String email, String senha, Integer tipo){
        this.email = email;
        this.senha = senha;
        this.tipo = tipo;
    }

    public Integer getId(){
        return id;
    }

    public String getEmail(){
        return email;
    }

    public String getSenha(){
        return senha;
    }

    public Integer getTipo(){
        return tipo;
    }

    public String getGoogleSubject() { return googleSubject; }

    public void setGoogleSubject(String googleSubject) { this.googleSubject = googleSubject; }

    public void setEmail(String email) {
        this.email = email;
        emailVerificacaoId = null;
        limparConfirmacaoPendente();
    }

    public String getEmailVerificacaoId() { return emailVerificacaoId; }
    public boolean emailConfirmado() { return emailVerificacaoId != null; }
    public Instant getConfirmacaoEmailExpiraEm() { return confirmacaoEmailExpiraEm; }

    void solicitarConfirmacao(String hash, Instant expiraEm) {
        confirmacaoEmailHash = hash;
        confirmacaoEmailExpiraEm = expiraEm;
    }

    public void confirmarEmail() {
        emailVerificacaoId = UUID.randomUUID().toString();
        limparConfirmacaoPendente();
    }

    private void limparConfirmacaoPendente() {
        confirmacaoEmailHash = null;
        confirmacaoEmailExpiraEm = null;
    }

    public void setSenha(String senha){
        this.senha = senha;
    }

    public void setTipo(Integer tipo){
        this.tipo = tipo;
    }
}

