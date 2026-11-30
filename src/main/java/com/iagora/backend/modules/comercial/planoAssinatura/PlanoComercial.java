package com.iagora.backend.modules.comercial.planoAssinatura;

public enum PlanoComercial {
    CASA_EM_ORDEM(1, 150),
    INDEPENDENCIA(1, 300),
    HOLOFOTE(2, 0);

    private final int tipoConta;
    private final int limiteGora;

    PlanoComercial(int tipoConta, int limiteGora) {
        this.tipoConta = tipoConta;
        this.limiteGora = limiteGora;
    }

    public int tipoConta() { return tipoConta; }
    public int limiteGora() { return limiteGora; }

    public static int tipoConta(String codigo) {
        return codigo == null ? 1 : valueOf(codigo).tipoConta();
    }

    public static int limiteGora(String codigo) {
        return codigo == null ? CASA_EM_ORDEM.limiteGora() : valueOf(codigo).limiteGora();
    }
}
