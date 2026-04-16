package com.nekova.backend.service;

import com.nekova.backend.entity.VerificationCode;
import com.nekova.backend.entity.VerificationScene;
import com.nekova.backend.repository.VerificationCodeRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.thymeleaf.TemplateEngine;
import org.thymeleaf.context.Context;

import jakarta.mail.internet.MimeMessage;
import java.time.LocalDateTime;
import java.util.Optional;
import java.util.Random;

@Service
@RequiredArgsConstructor
@Slf4j
public class EmailService {

    private final JavaMailSender mailSender;
    private final VerificationCodeRepository verificationCodeRepository;
    private final TemplateEngine templateEngine;

    @Value("${spring.mail.username:unknown}")
    private String fromEmail;

    @Transactional
    public void sendVerificationCode(String toEmail) {
        sendVerificationCode(toEmail, VerificationScene.REGISTER);
    }

    @Transactional
    public void sendVerificationCode(String toEmail, VerificationScene scene) {
        String code = generateCode();

        // Save or update code in DB
        Optional<VerificationCode> existing = verificationCodeRepository.findByEmail(toEmail);
        VerificationCode verificationCode;
        if (existing.isPresent()) {
            verificationCode = existing.get();
            verificationCode.setCode(code);
            verificationCode.setExpiresAt(LocalDateTime.now().plusMinutes(10)); // 10 minutes expiry
        } else {
            verificationCode = VerificationCode.builder()
                    .email(toEmail)
                    .code(code)
                    .expiresAt(LocalDateTime.now().plusMinutes(10))
                    .build();
        }
        verificationCodeRepository.save(verificationCode);


        // Send HTML email using Thymeleaf template
        try {
            Context context = new Context();
            VerificationScene resolvedScene = scene != null ? scene : VerificationScene.REGISTER;
            context.setVariable("code", code);
            context.setVariable("title", resolvedScene == VerificationScene.RESET_PASSWORD ? "Nekova 重置密码验证" : "Nekova 注册验证");
            context.setVariable("message", resolvedScene == VerificationScene.RESET_PASSWORD
                    ? "我们收到了重置密码请求。请在找回密码页面输入下方的 6 位数字验证码。"
                    : "感谢您注册 Nekova 平台。我们需要验证您的邮箱地址以完成注册流程。请在注册页面输入下方的 6 位数字验证码。");
            String htmlContent = templateEngine.process("verification-email", context);

            MimeMessage mimeMessage = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(mimeMessage, true, "UTF-8");

            helper.setFrom(fromEmail);
            helper.setTo(toEmail);
            helper.setSubject(resolvedScene == VerificationScene.RESET_PASSWORD ? "[Nekova]您的重置密码验证码" : "[Nekova]您的注册验证码");
            helper.setText(htmlContent, true); // 设置为 true 表示发送 HTML

            mailSender.send(mimeMessage);
            log.info("Sent verification email template to {}", toEmail);
        } catch (Exception e) {
            log.error("Failed to send HTML email template to {}", toEmail, e);
            throw new RuntimeException("发送验证邮件失败");
        }
    }

    public boolean verifyCode(String email, String code) {
        return verifyCode(email, code, null);
    }

    public boolean verifyCode(String email, String code, VerificationScene scene) {
        Optional<VerificationCode> record = verificationCodeRepository.findByEmail(email);
        if (record.isEmpty()) {
            return false;
        }
        VerificationCode vc = record.get();
        if (vc.getExpiresAt().isBefore(LocalDateTime.now())) {
            return false;
        }
        return vc.getCode().equals(code);
    }

    @Transactional
    public boolean consumeVerificationCode(String email, String code, VerificationScene scene) {
        Optional<VerificationCode> record = verificationCodeRepository.findByEmail(email);
        if (record.isEmpty()) {
            return false;
        }
        VerificationCode vc = record.get();
        if (vc.getExpiresAt().isBefore(LocalDateTime.now())) {
            verificationCodeRepository.delete(vc);
            return false;
        }
        if (!vc.getCode().equals(code)) {
            return false;
        }
        verificationCodeRepository.delete(vc);
        return true;
    }

    private String generateCode() {
        Random random = new Random();
        int code = 100000 + random.nextInt(900000);
        return String.valueOf(code);
    }
}
