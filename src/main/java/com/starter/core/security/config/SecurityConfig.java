package com.starter.core.security.config;

import com.starter.core.common.constants.ApiConstants;
import com.starter.core.config.AppProperties;
import com.starter.core.config.FeatureFlagsProperties;
import com.starter.core.security.authorization.PermissionCodes;
import com.starter.core.security.filter.BffServiceAuthenticationFilter;
import com.starter.core.security.filter.JwtAuthenticationFilter;
import com.starter.core.security.handler.CustomAccessDeniedHandler;
import com.starter.core.security.handler.CustomAuthenticationEntryPoint;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.security.web.csrf.CookieCsrfTokenRepository;
import org.springframework.security.web.csrf.CsrfTokenRequestAttributeHandler;
import org.springframework.security.web.header.writers.CrossOriginOpenerPolicyHeaderWriter;
import org.springframework.security.web.header.writers.ReferrerPolicyHeaderWriter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

@Configuration
@EnableWebSecurity
@EnableMethodSecurity
@RequiredArgsConstructor
public class SecurityConfig {

    private final JwtAuthenticationFilter jwtAuthenticationFilter;
    private final BffServiceAuthenticationFilter bffServiceAuthenticationFilter;
    private final CustomAuthenticationEntryPoint authenticationEntryPoint;
    private final CustomAccessDeniedHandler accessDeniedHandler;
    private final AppProperties appProperties;
    private final FeatureFlagsProperties featureFlags;

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        CsrfTokenRequestAttributeHandler requestHandler = new CsrfTokenRequestAttributeHandler();
        requestHandler.setCsrfRequestAttributeName(null);

        http.cors(cors -> cors.configurationSource(corsConfigurationSource()))
                .csrf(
                        csrf ->
                                csrf.csrfTokenRepository(
                                                CookieCsrfTokenRepository.withHttpOnlyFalse())
                                        .csrfTokenRequestHandler(requestHandler)
                                        .ignoringRequestMatchers(
                                                SecurityEndpointConstants.CSRF_IGNORED_ENDPOINTS)
                                        .ignoringRequestMatchers(
                                                request -> {
                                                    String auth =
                                                            request.getHeader(
                                                                    HttpHeaders.AUTHORIZATION);
                                                    return auth != null
                                                            && auth.startsWith(
                                                                    ApiConstants.BEARER_PREFIX);
                                                }))
                .sessionManagement(
                        session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .exceptionHandling(
                        ex ->
                                ex.authenticationEntryPoint(authenticationEntryPoint)
                                        .accessDeniedHandler(accessDeniedHandler))
                .headers(
                        headers ->
                                headers.contentTypeOptions(opt -> {})
                                        .frameOptions(frame -> frame.deny())
                                        .referrerPolicy(
                                                ref ->
                                                        ref.policy(
                                                                ReferrerPolicyHeaderWriter
                                                                        .ReferrerPolicy
                                                                        .STRICT_ORIGIN_WHEN_CROSS_ORIGIN))
                                        .permissionsPolicyHeader(
                                                perm ->
                                                        perm.policy(
                                                                "camera=(), microphone=(),"
                                                                        + " geolocation=()"))
                                        .crossOriginOpenerPolicy(
                                                coop ->
                                                        coop.policy(
                                                                CrossOriginOpenerPolicyHeaderWriter
                                                                        .CrossOriginOpenerPolicy
                                                                        .SAME_ORIGIN)))
                .authorizeHttpRequests(
                        auth -> {
                            auth.requestMatchers(SecurityEndpointConstants.PUBLIC_GET_ENDPOINTS)
                                    .permitAll();
                            auth.requestMatchers(
                                            HttpMethod.POST,
                                            SecurityEndpointConstants.PUBLIC_AUTH_POST_ENDPOINTS)
                                    .permitAll();
                            if (featureFlags.isSwagger()) {
                                auth.requestMatchers(SecurityEndpointConstants.SWAGGER_ENDPOINTS)
                                        .permitAll();
                            }
                            auth.requestMatchers("/actuator/**")
                                    .hasAuthority(PermissionCodes.SETTINGS_MANAGE);
                            auth.anyRequest().authenticated();
                        })
                .addFilterBefore(
                        bffServiceAuthenticationFilter, UsernamePasswordAuthenticationFilter.class)
                .addFilterBefore(
                        jwtAuthenticationFilter, UsernamePasswordAuthenticationFilter.class);

        return http.build();
    }

    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration config = new CorsConfiguration();
        AppProperties.Cors corsProps = appProperties.getCors();
        config.setAllowedOrigins(corsProps.getAllowedOrigins());
        config.setAllowedMethods(corsProps.getAllowedMethods());
        config.setAllowedHeaders(corsProps.getAllowedHeaders());
        config.setExposedHeaders(corsProps.getExposedHeaders());
        config.setAllowCredentials(corsProps.isAllowCredentials());
        config.setMaxAge(corsProps.getMaxAgeSeconds());

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", config);
        return source;
    }
}
