package app.config;

import app.servicios.UsuarioDetailsService;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
public class SecurityConfig {

    private final UsuarioDetailsService usuarioDetailsService;

    public SecurityConfig(UsuarioDetailsService usuarioDetailsService) {
        this.usuarioDetailsService = usuarioDetailsService;
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
                .csrf(csrf -> csrf.disable()) // para pruebas
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers("/css/**", "/js/**", "/img/**", "/fonts/**", "/auth/**").permitAll()
                        .requestMatchers("/perfil/**").authenticated()
                        .requestMatchers("/solicitud/visualizar/**", "solicitud/current-cita-manager/**", "/centros/**").hasAnyRole("Tecnico", "Personal_Administrativo", "Admin")
                        .requestMatchers(
                                "/dashboard/**",
                                "/solicitud/**",
                                "/citas/**",
                                "/reportes/**",
                                "/empleados/**",
                                "/clientes",
                                "/cliente/**",
                                "/centros-medicos/**"
                        ).hasRole("Personal_Administrativo")
                        .requestMatchers("/tecnico/**", "/agenda/**").hasRole("Tecnico")
                        .requestMatchers("/clt/**").hasRole("Cliente")
                        .anyRequest().authenticated()
                )
                .formLogin(form -> form
                        .loginPage("/auth/login")
                        .loginProcessingUrl("/auth/login")
                        .usernameParameter("username")
                        .passwordParameter("password")
                        .defaultSuccessUrl("/", true)
                        .failureUrl("/auth/login?error")
                        .permitAll()
                )
                .logout(logout -> logout
                        .logoutUrl("/logout")
                        .logoutSuccessUrl("/auth/login?logout")
                        .permitAll()
                )
                .userDetailsService(usuarioDetailsService)
                .sessionManagement(session -> session
                        .invalidSessionUrl("/auth/login?invalid")
                        .maximumSessions(1)
                        .expiredUrl("/auth/login?expired")
                )
                .rememberMe(remember -> remember
                        .key("uniqueAndSecret")
                        .tokenValiditySeconds(86400) // 24 hours
                );;

        return http.build();
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}
