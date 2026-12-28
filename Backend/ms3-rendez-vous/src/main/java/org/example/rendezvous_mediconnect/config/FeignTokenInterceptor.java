package org.example.rendezvous_mediconnect.config;

import feign.RequestInterceptor;
import feign.RequestTemplate;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

/** Recopie l'en-tete Authorization de la requete recue dans chaque appel Feign (voir Documentation/Keycloak.md). */
@Component
public class FeignTokenInterceptor implements RequestInterceptor {

    @Override
    public void apply(RequestTemplate template) {
        ServletRequestAttributes attrs = (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
        if (attrs == null) return;
        String authorization = attrs.getRequest().getHeader("Authorization");
        if (authorization != null) {
            template.header("Authorization", authorization);
        }
    }
}
