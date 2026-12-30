package com.github.lemeuralex.prediction_depenses.utilisateur.internal;

import java.nio.charset.StandardCharsets;
import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;

/** Clé et algorithme des JWT : HS256 est imposé à la création comme à la vérification. */
@Configuration(proxyBeanMethods = false)
class ConfigurationJeton {

    private static final int OCTETS_MIN = 32;

    @Bean
    SecretKey cleJeton(@Value("${connexion.jwt-secret}") String secret) {
        byte[] octets = secret.getBytes(StandardCharsets.UTF_8);
        if (octets.length < OCTETS_MIN) {
            // Jamais la valeur : ce message est écrit dans les logs
            throw new IllegalStateException(
                    "JWT_SECRET est absent ou trop court : %d octets minimum".formatted(OCTETS_MIN));
        }
        return new SecretKeySpec(octets, "HmacSHA256");
    }

    @Bean
    JwtEncoder jwtEncoder(SecretKey cleJeton) {
        return NimbusJwtEncoder.withSecretKey(cleJeton)
                .algorithm(MacAlgorithm.HS256)
                .build();
    }

    @Bean
    JwtDecoder jwtDecoder(SecretKey cleJeton) {
        return NimbusJwtDecoder.withSecretKey(cleJeton)
                .macAlgorithm(MacAlgorithm.HS256)
                .build();
    }
}
