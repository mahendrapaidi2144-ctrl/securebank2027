package com.securebank;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.boot.web.servlet.support.SpringBootServletInitializer;

/**
 * Entry point.
 * - main()      : used when running "java -jar banking-app.war" (Docker / EKS)
 * - configure() : used when the WAR is dropped into an external Tomcat (EC2 / CodeDeploy)
 */
@SpringBootApplication
public class BankingApplication extends SpringBootServletInitializer {

    public static void main(String[] args) {
        SpringApplication.run(BankingApplication.class, args);
    }

    @Override
    protected SpringApplicationBuilder configure(SpringApplicationBuilder builder) {
        return builder.sources(BankingApplication.class);
    }
}
