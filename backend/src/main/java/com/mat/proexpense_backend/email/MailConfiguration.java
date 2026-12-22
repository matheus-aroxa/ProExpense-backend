package com.mat.proexpense_backend.email;

import java.net.http.HttpClient;
import java.time.Duration;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

/** To add a provider: implement EmailSender, add a bean here and allow its name in MailProperties. */
@Configuration
@EnableConfigurationProperties(MailProperties.class)
public class MailConfiguration {

  private static final Logger logger = LoggerFactory.getLogger(MailConfiguration.class);

  @Bean
  @ConditionalOnProperty(name = "app.mail.provider", havingValue = "log", matchIfMissing = true)
  EmailSender logEmailSender() {
    logger.warn("Emails are written to the log and NOT sent. Set EMAIL_PROVIDER=brevo in production.");
    return new LogEmailSender();
  }

  @Bean
  @ConditionalOnProperty(name = "app.mail.provider", havingValue = "brevo")
  EmailSender brevoEmailSender(MailProperties properties) {
    JdkClientHttpRequestFactory requestFactory = new JdkClientHttpRequestFactory(
        HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build());
    requestFactory.setReadTimeout(Duration.ofSeconds(10));

    return new BrevoEmailSender(RestClient.builder().requestFactory(requestFactory), properties);
  }
}
