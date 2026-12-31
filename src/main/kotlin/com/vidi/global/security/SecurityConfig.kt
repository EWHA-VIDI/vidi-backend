package com.vidi.global.security

import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.http.HttpMethod
import org.springframework.security.config.Customizer
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity
import org.springframework.security.config.annotation.web.builders.HttpSecurity
import org.springframework.security.config.http.SessionCreationPolicy
import org.springframework.security.crypto.factory.PasswordEncoderFactories
import org.springframework.security.crypto.password.PasswordEncoder
import org.springframework.security.web.SecurityFilterChain
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter

@Configuration(proxyBeanMethods = false)
@EnableMethodSecurity
class SecurityConfig(
    private val errorWriter: SecurityErrorResponseWriter,
) {
    @Bean
    fun securityFilterChain(
        http: HttpSecurity,
        jwtProvider: JwtProvider,
        sessions: LoginSessions,
        authenticationEntryPoint: JsonAuthenticationEntryPoint,
        accessDeniedHandler: JsonAccessDeniedHandler,
    ): SecurityFilterChain =
        http
            .cors(Customizer.withDefaults())
            .csrf { it.disable() }
            .formLogin { it.disable() }
            .httpBasic { it.disable() }
            .logout { it.disable() }
            // 로그인은 기존 세션을 폐기하고 갱신은 ID를 교체한다. 일반 Bearer 요청에서는 ID를 유지한다.
            .sessionManagement {
                it
                    .sessionCreationPolicy(SessionCreationPolicy.STATELESS)
                    .sessionFixation { fixation -> fixation.none() }
            }.authorizeHttpRequests {
                it
                    .requestMatchers("/api/auth/**", "/actuator/health", "/actuator/health/**", "/error")
                    .permitAll()
                    .requestMatchers(HttpMethod.GET, "/api/me/status")
                    .authenticated()
                    .requestMatchers(HttpMethod.POST, "/api/me/applications")
                    .hasAuthority("REJECTED")
                    .requestMatchers("/api/admin/**")
                    .hasRole("ADMIN")
                    .requestMatchers("/api/investigator/**")
                    .hasRole("INVESTIGATOR")
                    .anyRequest()
                    .hasAuthority("ACTIVE")
            }.exceptionHandling {
                it
                    .authenticationEntryPoint(authenticationEntryPoint)
                    .accessDeniedHandler(accessDeniedHandler)
            }.addFilterBefore(
                JwtAuthenticationFilter(jwtProvider, sessions, errorWriter),
                UsernamePasswordAuthenticationFilter::class.java,
            ).build()

    @Bean
    fun passwordEncoder(): PasswordEncoder = PasswordEncoderFactories.createDelegatingPasswordEncoder()
}
