package com.veripay.ai;

import com.veripay.payments.ApiAdvice;
import com.veripay.payments.ServiceSecurity;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;
import org.springframework.context.annotation.Import;

@SpringBootApplication
@ConfigurationPropertiesScan
@Import({ServiceSecurity.class, ApiAdvice.class})
public class GenAiApplication {
    public static void main(String[] args) {
        SpringApplication.run(GenAiApplication.class, args);
    }
}
