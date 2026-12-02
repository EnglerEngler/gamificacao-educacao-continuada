package br.edu.unifacens.gamificacao.af.adapter;
import org.springframework.context.annotation.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.userdetails.*;
import org.springframework.security.provisioning.InMemoryUserDetailsManager;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.config.Customizer;
@Configuration
public class AfSecurity {
 @Bean @Profile("af") org.springframework.security.crypto.password.PasswordEncoder passwordEncoder(){return new BCryptPasswordEncoder();}
 @Bean @Profile("!af") SecurityFilterChain legacy(HttpSecurity h)throws Exception{return h.csrf(c->c.disable()).authorizeHttpRequests(a->a.anyRequest().permitAll()).build();}
 @Bean @Profile("af") SecurityFilterChain af(HttpSecurity h)throws Exception{return h.csrf(c->c.disable()).sessionManagement(s->s.sessionCreationPolicy(SessionCreationPolicy.STATELESS)).authorizeHttpRequests(a->a.requestMatchers("/actuator/health","/api/af/internal/**").permitAll().requestMatchers(org.springframework.http.HttpMethod.POST,"/api/af/courses").hasRole("GESTOR").requestMatchers("/api/af/training","/api/af/training/**","/api/af/collaborators","/api/af/collaborators/**").hasRole("GESTOR").requestMatchers("/api/af/**").authenticated().anyRequest().denyAll()).httpBasic(Customizer.withDefaults()).build();}
 @Bean @Profile("af") UserDetailsService users(@Value("${AF_ADMIN_PASSWORD:gestor-af-2026}")String admin,@Value("${AF_STUDENT_PASSWORD:aluno-af-2026}")String aluno,@Value("${AF_OTHER_PASSWORD:outra-af-2026}")String outra){var e=new BCryptPasswordEncoder();return new InMemoryUserDetailsManager(User.withUsername("gestor").password(e.encode(admin)).roles("GESTOR","ALUNO").build(),User.withUsername("aluno").password(e.encode(aluno)).roles("ALUNO").build(),User.withUsername("outra").password(e.encode(outra)).roles("ALUNO").build());}
}
