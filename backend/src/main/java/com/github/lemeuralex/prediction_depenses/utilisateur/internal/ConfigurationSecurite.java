package com.github.lemeuralex.prediction_depenses.utilisateur.internal;

import com.github.lemeuralex.prediction_depenses.utilisateur.UtilisateurService;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import org.jspecify.annotations.Nullable;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.dao.DataAccessException;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.InternalAuthenticationServiceException;
import org.springframework.security.authentication.ProviderManager;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationProvider;
import org.springframework.security.oauth2.server.resource.web.authentication.BearerTokenAuthenticationConverter;
import org.springframework.security.oauth2.server.resource.web.authentication.BearerTokenAuthenticationFilter;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.security.web.authentication.AuthenticationFailureHandler;
import org.springframework.security.web.authentication.session.NullAuthenticatedSessionStrategy;
import org.springframework.security.web.servlet.util.matcher.PathPatternRequestMatcher;
import org.springframework.security.web.util.matcher.OrRequestMatcher;
import org.springframework.security.web.util.matcher.RequestMatcher;
import org.springframework.transaction.TransactionException;
import org.springframework.web.servlet.HandlerExceptionResolver;
import org.springframework.web.util.WebUtils;

@Configuration(proxyBeanMethods = false)
class ConfigurationSecurite {

    /** Accessibles sans authentification, mais toujours soumis à la protection CSRF. */
    private static final RequestMatcher ENDPOINTS_PUBLICS = new OrRequestMatcher(
            PathPatternRequestMatcher.pathPattern(HttpMethod.POST, "/api/utilisateurs"),
            PathPatternRequestMatcher.pathPattern(HttpMethod.POST, "/api/connexion"),
            PathPatternRequestMatcher.pathPattern(HttpMethod.GET, "/api/connexion/demonstration"),
            PathPatternRequestMatcher.pathPattern(HttpMethod.POST, "/api/connexion/demonstration"),
            PathPatternRequestMatcher.pathPattern(HttpMethod.GET, "/actuator/health"));

    @Bean
    SecurityFilterChain securityFilterChain(
            HttpSecurity http,
            JwtDecoder jwtDecoder,
            UtilisateurService utilisateurService,
            @Qualifier("handlerExceptionResolver") HandlerExceptionResolver resolveurErreurs) {
        // Les filtres s'exécutent avant les controllers : sans ce relais, GestionnaireErreurs ne verrait pas leurs
        // erreurs
        AuthenticationEntryPoint nonAuthentifie =
                (request, response, exception) -> resolveurErreurs.resolveException(request, response, null, exception);
        // Panne pendant la vérification du jeton : c'est sa cause qui est transmise, pour répondre 500 et non 401
        AuthenticationFailureHandler echecJeton = (request, response, exception) -> resolveurErreurs.resolveException(
                request,
                response,
                null,
                exception instanceof InternalAuthenticationServiceException
                                && exception.getCause() instanceof Exception cause
                        ? cause
                        : exception);
        AccessDeniedHandler accesRefuse =
                (request, response, exception) -> resolveurErreurs.resolveException(request, response, null, exception);

        return http.authorizeHttpRequests(requetes -> requetes.requestMatchers(ENDPOINTS_PUBLICS)
                        .permitAll()
                        .anyRequest()
                        .authenticated())
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                // En STATELESS, Spring renouvellerait le jeton CSRF à chaque requête authentifiée : une écriture lancée
                // en parallèle d'une autre requête serait refusée
                .csrf(csrf -> csrf.spa().sessionAuthenticationStrategy(new NullAuthenticatedSessionStrategy()))
                .logout(AbstractHttpConfigurer::disable)
                .exceptionHandling(erreurs ->
                        erreurs.authenticationEntryPoint(nonAuthentifie).accessDeniedHandler(accesRefuse))
                .addFilter(filtreJeton(fournisseurJeton(jwtDecoder, utilisateurService), nonAuthentifie, echecJeton))
                .build();
    }

    /**
     * Déclaré ici et non avec {@code oauth2ResourceServer}, qui désactive CSRF pour toute requête portant un jeton.
     *
     * <p>Pas de {@code @Bean} : Spring Boot enregistrerait aussi ce filtre en dehors de la chaîne de sécurité.
     */
    private static BearerTokenAuthenticationFilter filtreJeton(
            JwtAuthenticationProvider fournisseurJeton,
            AuthenticationEntryPoint nonAuthentifie,
            AuthenticationFailureHandler echecJeton) {
        BearerTokenAuthenticationConverter lecteurJeton = new BearerTokenAuthenticationConverter();
        lecteurJeton.setBearerTokenResolver(ConfigurationSecurite::lireJeton);

        BearerTokenAuthenticationFilter filtre =
                new BearerTokenAuthenticationFilter(new ProviderManager(fournisseurJeton), lecteurJeton);
        // Jeton impossible à lire, puis jeton refusé
        filtre.setAuthenticationEntryPoint(nonAuthentifie);
        filtre.setAuthenticationFailureHandler(echecJeton);
        return filtre;
    }

    /** Vérifie aussi le compte : sans cela, un jeton survivrait à sa suppression. */
    private static JwtAuthenticationProvider fournisseurJeton(
            JwtDecoder jwtDecoder, UtilisateurService utilisateurService) {
        JwtAuthenticationConverter convertisseur = new JwtAuthenticationConverter();

        JwtAuthenticationProvider fournisseur = new JwtAuthenticationProvider(jwtDecoder);
        fournisseur.setJwtAuthenticationConverter(jeton -> {
            try {
                utilisateurService.verifierCompteExistant(Long.valueOf(jeton.getSubject()));
            } catch (DataAccessException | TransactionException panne) {
                // Le filtre ne traite que les erreurs d'authentification : toute autre remonterait jusqu'à Tomcat
                throw new InternalAuthenticationServiceException("Compte non vérifiable", panne);
            }
            return convertisseur.convert(jeton);
        });
        return fournisseur;
    }

    /** Ignoré sur les endpoints publics : un cookie invalide ne doit pas empêcher de se connecter. */
    @Nullable
    private static String lireJeton(HttpServletRequest request) {
        if (ENDPOINTS_PUBLICS.matches(request)) {
            return null;
        }
        Cookie cookie = WebUtils.getCookie(request, CookieConnexion.NOM);
        return cookie == null ? null : cookie.getValue();
    }
}
