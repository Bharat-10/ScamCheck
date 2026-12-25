package com.scamcheck;

import com.scamcheck.check.LinkChecker;
import com.scamcheck.check.RuleChecker;
import com.scamcheck.check.ScamChecker;
import com.scamcheck.check.ScamClassifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@SpringBootApplication
public class ScamCheckApplication {

    public static void main(String[] args) {
        SpringApplication.run(ScamCheckApplication.class, args);
    }

    @Bean
    ScamChecker scamChecker() {
        return new ScamChecker(new RuleChecker(), new LinkChecker(), ScamClassifier.load());
    }

    @Bean
    WebMvcConfigurer cors(@Value("${allowed.origin}") String origin) {
        return new WebMvcConfigurer() {
            @Override
            public void addCorsMappings(CorsRegistry registry) {
                registry.addMapping("/api/**").allowedOrigins(origin).allowedMethods("GET", "POST");
            }
        };
    }
}
