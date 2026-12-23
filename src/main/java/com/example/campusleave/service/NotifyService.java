package com.example.campusleave.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.ZoneOffset;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Base64;
import java.util.Map;
import java.util.TreeMap;
import java.util.UUID;

@Service
public class NotifyService {

    private static final Logger log = LoggerFactory.getLogger(NotifyService.class);
    private static final DateTimeFormatter TIMESTAMP = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss'Z'");

    @Autowired(required = false)
    private JavaMailSender mailSender;

    @Value("${spring.mail.username:}")
    private String mailUsername;

    @Value("${aliyun.sms.access-key-id:}")
    private String smsKeyId;

    @Value("${aliyun.sms.access-key-secret:}")
    private String smsKeySecret;

    @Value("${aliyun.sms.sign-name:}")
    private String smsSignName;

    @Value("${aliyun.sms.template-code:}")
    private String smsTemplateCode;

    public void sendResetCode(String email, String code) {
        String subject = "校园学生请假管理系统 - 密码重置验证码";
        String content = "您正在重置登录密码，验证码为：" + code + "，5 分钟内有效。如非本人操作，请忽略本邮件。";
        sendMail(email, subject, content, code);
    }

    public void sendLoginCode(String phone, String code) {
        if (!smsConfigured()) {
            log.warn("[短信未配置] 手机号 {} 的登录验证码为 {}", phone, code);
            return;
        }
        try {
            Map<String, String> params = new TreeMap<>();
            params.put("AccessKeyId", smsKeyId);
            params.put("Action", "SendSms");
            params.put("Format", "JSON");
            params.put("PhoneNumbers", phone);
            params.put("RegionId", "cn-hangzhou");
            params.put("SignName", smsSignName);
            params.put("SignatureMethod", "HMAC-SHA1");
            params.put("SignatureNonce", UUID.randomUUID().toString());
            params.put("SignatureVersion", "1.0");
            params.put("TemplateCode", smsTemplateCode);
            params.put("TemplateParam", "{\"code\":\"" + code + "\"}");
            params.put("Timestamp", ZonedDateTime.now(ZoneOffset.UTC).format(TIMESTAMP));
            params.put("Version", "2017-05-25");

            StringBuilder canonical = new StringBuilder();
            for (Map.Entry<String, String> entry : params.entrySet()) {
                if (canonical.length() > 0) {
                    canonical.append("&");
                }
                canonical.append(percentEncode(entry.getKey())).append("=").append(percentEncode(entry.getValue()));
            }
            String stringToSign = "GET&%2F&" + percentEncode(canonical.toString());
            Mac mac = Mac.getInstance("HmacSHA1");
            mac.init(new SecretKeySpec((smsKeySecret + "&").getBytes(StandardCharsets.UTF_8), "HmacSHA1"));
            String signature = Base64.getEncoder().encodeToString(mac.doFinal(stringToSign.getBytes(StandardCharsets.UTF_8)));

            String url = "https://dysmsapi.aliyuncs.com/?Signature=" + percentEncode(signature) + "&" + canonical;
            String response = httpGet(url);
            log.info("阿里云短信发送返回: {}", response);
            if (response == null || !response.contains("\"Code\":\"OK\"")) {
                throw new IllegalStateException("短信发送失败：" + response);
            }
        } catch (Exception e) {
            log.error("短信发送异常，验证码 {} 已写入日志供排查", code, e);
            throw new IllegalStateException("短信发送失败，请稍后再试");
        }
    }

    private void sendMail(String email, String subject, String content, String code) {
        if (mailSender == null || !StringUtils.hasText(mailUsername)
                || !StringUtils.hasText(System.getenv("MAIL_PASSWORD"))) {
            log.warn("[邮件未配置] 收件人 {} 的验证码为 {}，请设置 MAIL_USERNAME 与 MAIL_PASSWORD", email, code);
            return;
        }
        try {
            SimpleMailMessage message = new SimpleMailMessage();
            message.setFrom(mailUsername);
            message.setTo(email);
            message.setSubject(subject);
            message.setText(content);
            mailSender.send(message);
            log.info("验证码邮件已发送至 {}", email);
        } catch (Exception e) {
            log.error("邮件发送失败，验证码 {} 已写入日志供排查", code, e);
            throw new IllegalStateException("邮件发送失败，请稍后再试");
        }
    }

    private boolean smsConfigured() {
        return StringUtils.hasText(smsKeyId) && StringUtils.hasText(smsKeySecret)
                && StringUtils.hasText(smsSignName) && StringUtils.hasText(smsTemplateCode);
    }

    private static String percentEncode(String value) throws Exception {
        String encoded = URLEncoder.encode(value, "UTF-8");
        return encoded.replace("+", "%20").replace("*", "%2A").replace("%7E", "~");
    }

    private static String httpGet(String url) throws Exception {
        HttpURLConnection connection = (HttpURLConnection) new URL(url).openConnection();
        connection.setRequestMethod("GET");
        connection.setConnectTimeout(5000);
        connection.setReadTimeout(8000);
        int status = connection.getResponseCode();
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(
                status >= 400 ? connection.getErrorStream() : connection.getInputStream(), StandardCharsets.UTF_8))) {
            StringBuilder sb = new StringBuilder();
            String line;
            while ((line = reader.readLine()) != null) {
                sb.append(line);
            }
            return sb.toString();
        } finally {
            connection.disconnect();
        }
    }
}
