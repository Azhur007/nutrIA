package br.umc.nutria.email;

import br.umc.nutria.config.NutriaProperties;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(prefix = "nutria.mail", name = "modo", havingValue = "smtp", matchIfMissing = true)
public class EnvioEmailSmtp implements EnvioEmail {

    private static final Logger log = LoggerFactory.getLogger(EnvioEmailSmtp.class);

    private final ObjectProvider<JavaMailSender> mailSender;
    private final NutriaProperties propriedades;

    public EnvioEmailSmtp(ObjectProvider<JavaMailSender> mailSender, NutriaProperties propriedades) {
        this.mailSender = mailSender;
        this.propriedades = propriedades;
    }

    @Async
    @Override
    public void enviar(String para, String assunto, String texto) {
        JavaMailSender sender = mailSender.getIfAvailable();
        if (sender == null) {
            log.error("Envio de e-mail não configurado (defina MAIL_HOST). Mensagem não enviada.");
            return;
        }
        try {
            SimpleMailMessage mensagem = new SimpleMailMessage();
            mensagem.setFrom(propriedades.mail().remetente());
            mensagem.setTo(para);
            mensagem.setSubject(assunto);
            mensagem.setText(texto);
            sender.send(mensagem);
        } catch (RuntimeException e) {
            log.error("Falha ao enviar e-mail: {}", e.getClass().getSimpleName());
        }
    }
}
