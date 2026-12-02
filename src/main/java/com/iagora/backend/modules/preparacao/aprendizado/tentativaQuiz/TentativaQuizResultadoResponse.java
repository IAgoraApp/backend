package com.iagora.backend.modules.preparacao.aprendizado.tentativaQuiz;

import java.math.BigDecimal;

import java.util.List;

public record TentativaQuizResultadoResponse(
    Integer tentativaId, BigDecimal pontuacao, Integer totalQuestoes, Integer acertos, List<Pergunta> perguntas
) {
    public record Pergunta(
        Integer questaoId, String enunciado, boolean acertou, String respostaMarcada, List<String> respostasCorretas
    ) {}
}
