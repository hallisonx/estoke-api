package br.com.estoke.estoke_api.service;

import br.com.estoke.estoke_api.entity.ClienteEntity;
import br.com.estoke.estoke_api.repository.ClienteRepository;
import br.com.estoke.estoke_api.repository.ConfiguracaoRepository;
import jakarta.mail.MessagingException;
import jakarta.mail.internet.InternetAddress;
import jakarta.mail.internet.MimeMessage;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.MailException;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;

import java.io.UnsupportedEncodingException;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.NoSuchElementException;
import java.util.Optional;

@Service
public class EmailAniversarioService {

    static final String ASSUNTO = "Feliz aniversário!";
    static final String MENSAGEM =
            "Olá, %s! Hoje é seu aniversário e por isso você acabou de ganhar 15%% de desconto na sua próxima compra";
    static final String CHAVE_NOME_EMPRESA = "nome_empresa";

    private final ClienteRepository clienteRepository;
    private final ConfiguracaoRepository configuracaoRepository;
    private final JavaMailSender mailSender;
    private final String remetente;
    private final String respostaPara;

    public EmailAniversarioService(
            ClienteRepository clienteRepository,
            ConfiguracaoRepository configuracaoRepository,
            JavaMailSender mailSender,
            @Value("${spring.mail.username:}") String remetente,
            @Value("${app.mail.reply-to:}") String respostaPara) {
        this.clienteRepository = clienteRepository;
        this.configuracaoRepository = configuracaoRepository;
        this.mailSender = mailSender;
        this.remetente = remetente;
        this.respostaPara = respostaPara;
    }

    public void enviar(Long clienteId) {
        ClienteEntity cliente = clienteRepository.findById(clienteId)
                .orElseThrow(() -> new NoSuchElementException("Cliente não encontrado."));
        if (!cliente.isAtivo()) {
            throw new IllegalArgumentException("Cliente inativo.");
        }
        if (cliente.getEmail() == null || cliente.getEmail().isBlank()) {
            throw new IllegalArgumentException("Cliente sem e-mail cadastrado.");
        }
        LocalDate nascimento = cliente.getDataNascimento();
        LocalDate hoje = LocalDate.now();
        if (nascimento == null || nascimento.getMonth() != hoje.getMonth()
                || nascimento.getDayOfMonth() != hoje.getDayOfMonth()) {
            throw new IllegalArgumentException("O cliente não faz aniversário hoje.");
        }
        if (remetente == null || remetente.isBlank()) {
            throw new EmailNaoConfiguradoException(
                    "Envio de e-mail não configurado. Defina MAIL_USERNAME e MAIL_PASSWORD.");
        }

        try {
            MimeMessage mensagem = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(mensagem, StandardCharsets.UTF_8.name());
            helper.setFrom(remetente, nomeLoja().orElse(null));
            if (respostaPara != null && !respostaPara.isBlank()) {
                helper.setReplyTo(new InternetAddress(respostaPara.trim()));
            }
            helper.setTo(cliente.getEmail().trim());
            helper.setSubject(ASSUNTO);
            helper.setText(MENSAGEM.formatted(cliente.getNome().trim()));
            mailSender.send(mensagem);
        } catch (MessagingException | UnsupportedEncodingException | MailException exception) {
            throw new FalhaEnvioEmailException("Não foi possível enviar o e-mail.", exception);
        }
    }

    private Optional<String> nomeLoja() {
        return configuracaoRepository.findByChaveAndAtivoTrue(CHAVE_NOME_EMPRESA)
                .map(configuracao -> configuracao.getValor().replaceAll("\\p{Cntrl}", " ").trim())
                .filter(nome -> !nome.isEmpty());
    }

    public static class EmailNaoConfiguradoException extends RuntimeException {
        public EmailNaoConfiguradoException(String mensagem) {
            super(mensagem);
        }
    }

    public static class FalhaEnvioEmailException extends RuntimeException {
        public FalhaEnvioEmailException(String mensagem, Throwable causa) {
            super(mensagem, causa);
        }
    }
}
