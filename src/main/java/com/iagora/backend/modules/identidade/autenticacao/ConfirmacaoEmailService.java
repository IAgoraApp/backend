package com.iagora.backend.modules.identidade.autenticacao;

import com.iagora.backend.exception.RegraNegocioException;
import com.iagora.backend.modules.identidade.resetSenha.EmailService;
import jakarta.transaction.Transactional;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Duration;
import java.time.Instant;
import java.util.HexFormat;
import java.util.UUID;
import java.util.concurrent.Executor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.task.TaskRejectedException;
import org.springframework.http.HttpStatus;
import org.springframework.mail.MailException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.event.TransactionalEventListener;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.util.UriComponentsBuilder;

@Service
public class ConfirmacaoEmailService {
    private static final Logger log = LoggerFactory.getLogger(ConfirmacaoEmailService.class);
    private static final Duration VALIDADE = Duration.ofHours(24);
    private static final Duration INTERVALO_REENVIO = Duration.ofMinutes(1);

    private final UserRepository usuarios;
    private final EmailService emailService;
    private final TransactionTemplate transacao;
    private final String frontendUrl;
    private final Executor entregas;

    public ConfirmacaoEmailService(UserRepository usuarios, EmailService emailService,
            PlatformTransactionManager transactionManager,
            @Qualifier("envioConfirmacaoEmail") Executor entregas,
            @Value("${IAGORA_FRONTEND_URL:https://iagoraweb.com.br}") String frontendUrl) {
        this.usuarios = usuarios;
        this.emailService = emailService;
        this.transacao = new TransactionTemplate(transactionManager);
        this.transacao.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
        this.frontendUrl = frontendUrl;
        this.entregas = entregas;
    }

    record EmailAlterado(String email) {}

    @TransactionalEventListener
    public void aposAlterarEmail(EmailAlterado evento) {
        solicitar(evento.email());
    }

    public boolean solicitar(String entrada) {
        String email = AuthService.validarEmail(entrada);
        try {
            emailService.verificarConfiguracao();
            String token = transacao.execute(status -> reservarToken(email));
            if (token != null) {
                entregas.execute(() -> entregar(email, token));
            }
            return true;
        } catch (TaskRejectedException erro) {
            log.warn("Fila de confirmação de e-mail ocupada");
            return false;
        } catch (RegraNegocioException erro) {
            if (erro.getStatus() == HttpStatus.SERVICE_UNAVAILABLE) return false;
            throw erro;
        }
    }

    private void entregar(String email, String token) {
        String link = UriComponentsBuilder.fromUriString(frontendUrl)
            .pathSegment("confirmar-email").fragment("token=" + token).build().toUriString();
        try {
            emailService.enviarEmail(email, "Confirme seu e-mail no I Agora",
                "Abra este link para confirmar seu endereço de e-mail:\n" + link
                + "\n\nO link vale por 24 horas. Se você não solicitou este cadastro, ignore a mensagem.");
        } catch (MailException erro) {
            log.warn("Falha no envio de confirmação de e-mail ({})", erro.getClass().getSimpleName());
        }
    }

    private String reservarToken(String email) {
        var usuario = usuarios.findByEmailIgnoreCase(email).orElse(null);
        if (usuario == null || usuario.emailConfirmado()) return null;

        Instant agora = Instant.now();
        Instant expira = usuario.getConfirmacaoEmailExpiraEm();
        if (expira != null && expira.minus(VALIDADE).plus(INTERVALO_REENVIO).isAfter(agora)) return null;

        String token = UUID.randomUUID().toString();
        usuario.solicitarConfirmacao(hash(token), agora.plus(VALIDADE));
        return token;
    }

    @Transactional
    public void confirmar(String token) {
        if (token == null || !token.matches("[0-9a-f]{8}(?:-[0-9a-f]{4}){3}-[0-9a-f]{12}")) {
            throw linkInvalido();
        }
        User usuario = usuarios.findByConfirmacaoEmailHash(hash(token)).orElseThrow(ConfirmacaoEmailService::linkInvalido);
        Instant expira = usuario.getConfirmacaoEmailExpiraEm();
        if (expira == null || !expira.isAfter(Instant.now())) throw linkInvalido();
        usuario.confirmarEmail();
    }

    private static RegraNegocioException linkInvalido() {
        return new RegraNegocioException(
            "Este link é inválido ou expirou. Solicite um novo e-mail de confirmação.", HttpStatus.BAD_REQUEST
        );
    }

    private static String hash(String token) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
                .digest(token.getBytes(StandardCharsets.US_ASCII)));
        } catch (NoSuchAlgorithmException erro) {
            throw new IllegalStateException("SHA-256 indisponível", erro);
        }
    }
}
