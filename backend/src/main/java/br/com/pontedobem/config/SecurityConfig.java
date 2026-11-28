
package br.com.pontedobem.config;

import br.com.pontedobem.security.CustomAuthenticationEntryPoint;
import br.com.pontedobem.security.CustomAccessDeniedHandler;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.ProviderManager;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.authorization.AuthorizationDecision;
import org.springframework.security.web.access.intercept.RequestAuthorizationContext;
import java.util.function.Supplier;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.oauth2.server.resource.authentication.JwtGrantedAuthoritiesConverter;

@Configuration
public class SecurityConfig {

    private final CustomAuthenticationEntryPoint authenticationEntryPoint;
    private final CustomAccessDeniedHandler accessDeniedHandler;

    public SecurityConfig(
            CustomAuthenticationEntryPoint authenticationEntryPoint,
            CustomAccessDeniedHandler accessDeniedHandler
    ) {
        this.authenticationEntryPoint = authenticationEntryPoint;
        this.accessDeniedHandler = accessDeniedHandler;
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http)
            throws Exception {

        http
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers(HttpMethod.POST, "/api/auth/alterar-senha")
                        .hasAuthority("FORCE_PASSWORD_CHANGE")
                        .requestMatchers(
                                "/swagger-ui/**",
                                "/swagger-ui.html",
                                "/v3/api-docs/**",
                                "/api/health")
                        .permitAll()
                        .requestMatchers(
                                HttpMethod.POST,
                                "/api/usuarios",
                                "/api/usuarios/doadores",
                                "/api/auth/login")
                        .access(this::autorizarRotaPublica)
                        .requestMatchers(
                                HttpMethod.GET,
                                "/api/tipos-beneficiarios/**")
                        .hasAnyRole("ADMIN", "BENEFICIARIO", "DOADOR")
                        .requestMatchers(HttpMethod.POST, "/api/tipos-beneficiarios")
                        .hasAnyRole("ADMIN", "BENEFICIARIO")
                        .requestMatchers("/api/tipos-beneficiarios/**")
                        .hasRole("ADMIN")
                        .requestMatchers(HttpMethod.POST, "/api/beneficiarios")
                        .hasRole("ADMIN")
                        .requestMatchers(HttpMethod.PUT, "/api/beneficiarios/**")
                        .hasRole("ADMIN")
                        .requestMatchers(HttpMethod.DELETE, "/api/beneficiarios/**")
                        .hasRole("ADMIN")
                        .requestMatchers(HttpMethod.GET, "/api/beneficiarios/**")
                        .hasAnyRole("ADMIN", "BENEFICIARIO")
                        .requestMatchers(HttpMethod.POST, "/api/doador")
                        .hasRole("ADMIN")
                        .requestMatchers(HttpMethod.PUT, "/api/doador/**")
                        .hasRole("ADMIN")
                        .requestMatchers(HttpMethod.DELETE, "/api/doador/**")
                        .hasRole("ADMIN")
                        .requestMatchers(HttpMethod.GET, "/api/doador/**")
                        .hasAnyRole("ADMIN", "DOADOR")
                        .requestMatchers(HttpMethod.GET, "/api/itens-doacao/gerenciamento")
                        .hasAnyRole("ADMIN", "DOADOR")
                        .requestMatchers(HttpMethod.GET, "/api/itens-doacao/**")
                        .hasAnyRole("ADMIN", "DOADOR", "BENEFICIARIO")
                        .requestMatchers(
                                HttpMethod.POST,
                                "/api/solicitacoes/*/aprovar",
                                "/api/solicitacoes/*/recusar",
                                "/api/solicitacoes/*/concluir-entrega")
                        .hasRole("ADMIN")
                        .requestMatchers("/api/itens-doacao/**")
                        .hasAnyRole("ADMIN", "DOADOR")
                        .requestMatchers(HttpMethod.GET, "/api/doacoes-efetivadas")
                        .hasAnyRole("ADMIN", "DOADOR", "BENEFICIARIO")
                        .requestMatchers("/api/relatorios/**")
                        .hasRole("ADMIN")
                        .requestMatchers(HttpMethod.GET, "/api/solicitacoes")
                        .hasAnyRole("ADMIN", "BENEFICIARIO", "DOADOR")
                        .requestMatchers(HttpMethod.POST, "/api/solicitacoes")
                        .hasAnyRole("ADMIN", "BENEFICIARIO")
                        .requestMatchers("/api/solicitacoes/**")
                        .hasAnyRole("ADMIN", "BENEFICIARIO")
                        .anyRequest().access(this::autorizarRotaAutenticada))

                .csrf(csrf -> csrf.disable())

                .formLogin(form -> form.disable())

                .httpBasic(basic -> basic.disable())

                .sessionManagement(session -> session
                        .sessionCreationPolicy(SessionCreationPolicy.STATELESS))

                .exceptionHandling(exception -> exception
                        .authenticationEntryPoint(authenticationEntryPoint)
                        .accessDeniedHandler(accessDeniedHandler))

                .oauth2ResourceServer(oauth2 -> oauth2
                        .authenticationEntryPoint(authenticationEntryPoint)
                        .jwt(jwt -> jwt
                                .jwtAuthenticationConverter(jwtAuthenticationConverter())));

        return http.build();
    }

    private AuthorizationDecision autorizarRotaPublica(
            Supplier<? extends Authentication> authentication,
            RequestAuthorizationContext context
    ) {
        return new AuthorizationDecision(!precisaAlterarSenha(authentication.get()));
    }

    private AuthorizationDecision autorizarRotaAutenticada(
            Supplier<? extends Authentication> authentication,
            RequestAuthorizationContext context
    ) {
        Authentication atual = authentication.get();
        return new AuthorizationDecision(
                atual.isAuthenticated()
                        && !(atual instanceof AnonymousAuthenticationToken)
                        && !precisaAlterarSenha(atual)
        );
    }

    private boolean precisaAlterarSenha(Authentication authentication) {
        return authentication.getAuthorities().stream()
                .anyMatch(authority -> authority.getAuthority().equals("FORCE_PASSWORD_CHANGE"));
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public DaoAuthenticationProvider authenticationProvider(
            UserDetailsService userDetailsService,
            PasswordEncoder passwordEncoder) {

        DaoAuthenticationProvider provider =
                new DaoAuthenticationProvider(userDetailsService);

        provider.setPasswordEncoder(passwordEncoder);

        return provider;
    }

    @Bean
    public AuthenticationManager authenticationManager(
            DaoAuthenticationProvider authenticationProvider) {

        return new ProviderManager(authenticationProvider);
    }

    @Bean
    public JwtAuthenticationConverter jwtAuthenticationConverter() {

        JwtGrantedAuthoritiesConverter authoritiesConverter =
                new JwtGrantedAuthoritiesConverter();

        authoritiesConverter.setAuthoritiesClaimName("authorities");
        authoritiesConverter.setAuthorityPrefix("");

        JwtAuthenticationConverter jwtConverter =
                new JwtAuthenticationConverter();

        jwtConverter.setJwtGrantedAuthoritiesConverter(authoritiesConverter);

        return jwtConverter;
    }
}
