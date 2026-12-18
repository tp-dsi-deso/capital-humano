package com.sorbeterebanado.capital_humano.config;

import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;

/**
 * Configuración central de Spring Security con autenticación por sesión HTTP
 * ({@code JSESSIONID}), control de acceso por roles, CORS con credenciales
 * habilitadas y cifrado de contraseñas con BCrypt.
 */
@Configuration
@EnableWebSecurity
public class SecurityConfig {

    private final List<String> allowedOrigins;

    /**
     * Crea la configuración de seguridad con los orígenes CORS permitidos.
     *
     * @param allowedOrigins lista de orígenes permitidos para el frontend.
     */
    public SecurityConfig(
            @Value("${app.cors.allowed-origins:http://localhost:3000}") List<String> allowedOrigins) {
        this.allowedOrigins = allowedOrigins;
    }

    /**
     * Define la cadena de filtros HTTP y las reglas de autorización por ruta y rol.
     *
     * @param http                      constructor de seguridad HTTP de Spring Security.
     * @param securityContextRepository repositorio encargado de persistir la sesión autenticada.
     * @return cadena de filtros configurada.
     * @throws Exception si ocurre un error al construir la configuración.
     */
    @Bean
    public SecurityFilterChain securityFilterChain(
            HttpSecurity http,
            SecurityContextRepository securityContextRepository) throws Exception {
        return http
                .cors(Customizer.withDefaults())
                .csrf(AbstractHttpConfigurer::disable)
                .formLogin(AbstractHttpConfigurer::disable)
                .httpBasic(AbstractHttpConfigurer::disable)
                .logout(AbstractHttpConfigurer::disable)
                .securityContext(ctx -> ctx.securityContextRepository(securityContextRepository))
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers(HttpMethod.OPTIONS, "/**").permitAll()
                        .requestMatchers("/auth/consultor/login", "/auth/candidato/login", "/auth/logout").permitAll()
                        .requestMatchers("/auth/me").authenticated()
                        .requestMatchers("/cuestionarios/**").hasRole("CANDIDATO")
                        .requestMatchers(
                                "/preguntas/**",
                                "/evaluaciones/**",
                                "/orden-merito/**",
                                "/candidatos/**",
                                "/puestos/**",
                                "/competencias/**")
                        .hasAnyRole("CONSULTOR", "ADMIN")
                        .anyRequest().authenticated())
                .exceptionHandling(ex -> ex
                        .authenticationEntryPoint((req, res, authEx) -> escribirError(
                                res, HttpStatus.UNAUTHORIZED,
                                "Debe iniciar sesión para acceder a este recurso."))
                        .accessDeniedHandler((req, res, deniedEx) -> escribirError(
                                res, HttpStatus.FORBIDDEN,
                                "No tiene permisos para acceder a este recurso.")))
                .build();
    }

    /**
     * Configura CORS en la capa de seguridad permitiendo envío de cookies de sesión.
     *
     * @return fuente de configuración CORS aplicada a todas las rutas.
     */
    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration config = new CorsConfiguration();
        config.setAllowedOrigins(allowedOrigins);
        config.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
        config.setAllowedHeaders(List.of("*"));
        config.setExposedHeaders(List.of("Content-Disposition"));
        config.setAllowCredentials(true);

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", config);
        return source;
    }

    /**
     * Provee el codificador BCrypt para verificar y generar hashes de contraseñas.
     *
     * @return instancia de {@link BCryptPasswordEncoder}.
     */
    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    /**
     * Provee el repositorio que persiste el {@code SecurityContext} en la {@code HttpSession}.
     *
     * @return repositorio basado en sesión HTTP.
     */
    @Bean
    public SecurityContextRepository securityContextRepository() {
        return new HttpSessionSecurityContextRepository();
    }

    /**
     * Escribe una respuesta de error JSON compatible con RFC 9457 ({@code ProblemDetail}).
     *
     * @param response respuesta HTTP donde escribir el cuerpo JSON.
     * @param status   código de estado HTTP a devolver.
     * @param detalle  mensaje legible del error.
     * @throws IOException si falla la escritura en la respuesta.
     */
    private void escribirError(HttpServletResponse response, HttpStatus status, String detalle) throws IOException {
        response.setStatus(status.value());
        response.setContentType(MediaType.APPLICATION_PROBLEM_JSON_VALUE);
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        response.getWriter().write("""
                {"type":"about:blank","title":"%s","status":%d,"detail":"%s"}"""
                .formatted(status.getReasonPhrase(), status.value(), detalle));
    }
}

