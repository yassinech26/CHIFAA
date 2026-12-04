package tn.chifaa;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.core.annotation.Order;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;
import jakarta.servlet.*;
import jakarta.servlet.http.*;
import java.io.IOException;
import java.util.List;
import tn.chifaa.staff.StaffSessions;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;

@Configuration(proxyBeanMethods = false)
class ApiSecurity {
    @Bean @Order(0)
    SecurityFilterChain publicDirectory(HttpSecurity http) throws Exception {
        return http.securityMatcher("/api/organisations","/api/organisations/**")
            .sessionManagement(s->s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .authorizeHttpRequests(a->a.requestMatchers(org.springframework.http.HttpMethod.GET,"/**").permitAll().anyRequest().denyAll()).build();
    }
    @Bean @Order(2)
    SecurityFilterChain staffApi(HttpSecurity http,StaffSessions sessions,ObjectProvider<JwtDecoder> decoders) throws Exception {
        http.securityMatcher("/api/staff/**","/api/admin/**").csrf(AbstractHttpConfigurer::disable)
            .sessionManagement(s->s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .exceptionHandling(e->e.authenticationEntryPoint((req,res,ex)->res.setStatus(401)))
            .authorizeHttpRequests(a->a.requestMatchers(org.springframework.http.HttpMethod.POST,"/api/staff/login")
                .permitAll().anyRequest().authenticated())
            .addFilterBefore(new OncePerRequestFilter() {
                @Override protected void doFilterInternal(HttpServletRequest req,HttpServletResponse res,FilterChain chain)
                    throws IOException,ServletException {
                    String header=req.getHeader("Authorization");
                    if(header!=null && header.startsWith("Bearer ")) {
                        var ticket=sessions.resolve(header.substring(7));
                        if(ticket!=null) SecurityContextHolder.getContext().setAuthentication(
                            new UsernamePasswordAuthenticationToken(ticket.staffId(),null,List.of()));
                    }
                    chain.doFilter(req,res);
                }
            },UsernamePasswordAuthenticationFilter.class);
        JwtDecoder decoder=decoders.getIfAvailable();
        if(decoder!=null) http.oauth2ResourceServer(r->r.bearerTokenResolver(req->{
            String h=req.getHeader("Authorization");
            return h!=null && h.startsWith("Bearer ") && h.substring(7).chars().filter(c->c=='.').count()==2 ? h.substring(7):null;
        }).jwt(j->j.decoder(decoder)));
        return http.build();
    }
    @Bean @Order(3)
    SecurityFilterChain denyUnknown(HttpSecurity http) throws Exception {
        return http.authorizeHttpRequests(a->a.anyRequest().denyAll()).build();
    }
}
