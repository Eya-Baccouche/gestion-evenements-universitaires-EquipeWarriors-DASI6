PS C:\Users\HP\Desktop\plannig salles> cd "c:\Users\HP\Desktop\plannig salles\planning-front"
>> npm start
>> 

> planning-front@0.0.0 start
> ng serve

Node packages may not be installed. Try installing with 'npm install'.
Error: Could not find the '@angular-devkit/build-angular:dev-server' builder's node package.
PS C:\Users\HP\Desktop\plannig salles\planning-front> npm start

> planning-front@0.0.0 start
> ng serve

Node packages may not be installed. Try installing with 'npm install'.
Error: Could not find the '@angular-devkit/build-angular:dev-server' builder's node package.
PS C:\Users\HP\Desktop\plannig salles\planning-front> package com.esprit.gateway;   // meme package que ApiGatewayApplication

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.reactive.EnableWebFluxSecurity;
import org.springframework.security.config.web.server.ServerHttpSecurity;
import org.springframework.security.web.server.SecurityWebFilterChain;

/** Atelier Keycloak Gateway : la Gateway valide le jeton JWT avant de router vers les microservices. */
@Configuration
@EnableWebFluxSecurity
public class SecurityConfig {

    @Bean
    public SecurityWebFilterChain securityWebFilterChain(ServerHttpSecurity http) {
        return http
                .csrf(ServerHttpSecurity.CsrfSpec::disable)
                .authorizeExchange(exchange -> exchange
                        .pathMatchers("/eureka/**", "/actuator/**").permitAll()
                        .anyExchange().authenticated())
                .oauth2ResourceServer(oauth -> oauth.jwt(Customizer.withDefaults()))
                .build();
    }
}
