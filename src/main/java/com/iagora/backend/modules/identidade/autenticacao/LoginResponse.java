package com.iagora.backend.modules.identidade.autenticacao;

public record LoginResponse(
    Integer id, String email, Integer tipo, String token, boolean novaConta,
    Integer momentoMoradia, boolean cadastroPendente, boolean confirmacaoSolicitada, String renovacao
) {
    public LoginResponse(Integer id, String email, Integer tipo, String token, boolean novaConta,
            Integer momentoMoradia, boolean cadastroPendente, boolean confirmacaoSolicitada) {
        this(id, email, tipo, token, novaConta, momentoMoradia, cadastroPendente, confirmacaoSolicitada, null);
    }

    LoginResponse comRenovacao(String segredo) {
        return new LoginResponse(id, email, tipo, token, novaConta, momentoMoradia, cadastroPendente, confirmacaoSolicitada, segredo);
    }

    static LoginResponse aguardandoConfirmacao(User usuario, boolean novaConta) {
        return new LoginResponse(usuario.getId(), usuario.getEmail(), usuario.getTipo(),
            null, novaConta, null, true, false);
    }

    LoginResponse comSolicitacao(boolean enviado) {
        return new LoginResponse(id, email, tipo, token, novaConta, momentoMoradia, cadastroPendente, enviado, renovacao);
    }
}
