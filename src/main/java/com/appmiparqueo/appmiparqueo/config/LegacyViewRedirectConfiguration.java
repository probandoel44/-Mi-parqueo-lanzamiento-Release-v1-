package com.appmiparqueo.appmiparqueo.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.ViewControllerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
public class LegacyViewRedirectConfiguration implements WebMvcConfigurer {

    @Override
    public void addViewControllers(ViewControllerRegistry registry) {
        registry.addRedirectViewController("/login.html", "/#/login");
        registry.addRedirectViewController("/dashboard", "/#/dashboard");
        registry.addRedirectViewController("/view/dashboard", "/#/dashboard");
        registry.addRedirectViewController("/view/cliente", "/#/cliente");
        registry.addRedirectViewController("/ocupacion", "/#/ocupacion");
        registry.addRedirectViewController("/movimientos", "/#/movimientos");
        registry.addRedirectViewController("/pagos", "/#/pagos");
        registry.addRedirectViewController("/alertas", "/#/alertas");
        registry.addRedirectViewController("/ubicacion-vehiculos", "/#/vehiculos");
        registry.addRedirectViewController("/fidelizacion", "/#/fidelizacion");
        registry.addRedirectViewController("/view/usuarios", "/#/usuarios");
        registry.addRedirectViewController("/view/usuarios/list", "/#/usuarios");
        registry.addRedirectViewController("/view/login", "/#/login");
        registry.addRedirectViewController("/main", "/#/login");
    }
}
