package com.appmiparqueo.appmiparqueo.config;

import com.appmiparqueo.appmiparqueo.model.Usuarios;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;
import org.springframework.context.annotation.Configuration;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.servlet.HandlerInterceptor;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
public class RoleAccessConfiguration implements WebMvcConfigurer {

    private final String adminEmail;

    public RoleAccessConfiguration(@Value("${app.admin.email}") String adminEmail) {
        this.adminEmail = adminEmail;
    }

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(new HandlerInterceptor() {
            @Override
            public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws Exception {
                String path = request.getRequestURI();
                if (path.equals("/dashboard") || path.equals("/view/dashboard")
                        || path.equals("/ocupacion") || path.equals("/movimientos")
                        || path.equals("/pagos") || path.equals("/alertas")
                        || path.equals("/ubicacion-vehiculos") || path.equals("/fidelizacion")
                        || path.equals("/view/usuarios") || path.startsWith("/view/usuarios/")) {
                    String hashRoute = path.equals("/ocupacion") ? "#/ocupacion"
                            : path.equals("/movimientos") ? "#/movimientos"
                            : path.equals("/pagos") ? "#/pagos"
                            : path.equals("/alertas") ? "#/alertas"
                            : path.equals("/ubicacion-vehiculos") ? "#/vehiculos"
                            : path.equals("/fidelizacion") ? "#/fidelizacion"
                            : "#/usuarios";
                    if (path.equals("/dashboard") || path.equals("/view/dashboard")) hashRoute = "#/dashboard";
                    response.sendRedirect("/" + hashRoute);
                    return false;
                }
                if ("OPTIONS".equalsIgnoreCase(request.getMethod())
                        && request.getRequestURI().startsWith("/api/")) {
                    return true;
                }
                HttpSession session = request.getSession(false);
                Usuarios user = session == null ? null : (Usuarios) session.getAttribute("authenticatedUser");
                if (user == null) {
                    if (request.getRequestURI().startsWith("/api/")) {
                        response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
                        response.setContentType("application/json");
                        response.setCharacterEncoding("UTF-8");
                        response.getWriter().write("{\"mensaje\":\"Autenticación requerida.\",\"codigo\":401}");
                        return false;
                    }
                    response.sendRedirect("/login.html");
                    return false;
                }

                if (path.startsWith("/api/vehiculos")) {
                    return true;
                }
                if (path.startsWith("/api/reservas")) {
                    return true;
                }
                if (path.startsWith("/api/eventos")) {
                    return true;
                }
                if (path.startsWith("/api/client")) {
                    if (user.getCorreo().equalsIgnoreCase(adminEmail)) {
                        response.setStatus(HttpServletResponse.SC_FORBIDDEN);
                        response.setContentType("application/json");
                        response.setCharacterEncoding("UTF-8");
                        response.getWriter().write("{\"mensaje\":\"Acceso denegado. Esta ruta requiere una cuenta cliente.\",\"codigo\":403}");
                        return false;
                    }
                    return true;
                }
                boolean adminApiManagement = path.startsWith("/api/usuarios") || path.startsWith("/api/admin");
                boolean usersManagement = path.startsWith("/view/usuarios") || adminApiManagement;
                boolean isAdmin = user.getCorreo().equalsIgnoreCase(adminEmail);
                if (usersManagement && !isAdmin) {
                    if (path.startsWith("/api/")) {
                        response.setStatus(HttpServletResponse.SC_FORBIDDEN);
                        response.setContentType("application/json");
                        response.setCharacterEncoding("UTF-8");
                        response.getWriter().write("{\"mensaje\":\"Acceso denegado. Se requiere rol administrativo.\",\"codigo\":403}");
                        return false;
                    }
                    response.sendError(HttpServletResponse.SC_FORBIDDEN);
                    return false;
                }
                if (!isAdmin) {
                    response.sendRedirect("/view/cliente");
                    return false;
                }
                return true;
            }
        }).addPathPatterns("/dashboard.html", "/dashboard", "/view/dashboard", "/view/usuarios", "/view/usuarios/**",
            "/api/usuarios", "/api/usuarios/**", "/api/admin/**", "/api/client/**", "/api/eventos",
            "/api/vehiculos", "/api/vehiculos/**", "/api/reservas", "/api/reservas/**", "/ocupacion", "/ocupacion/**", "/movimientos", "/movimientos/**",
            "/alertas", "/alertas/**", "/pagos", "/pagos/**", "/ubicacion-vehiculos", "/fidelizacion");
    }
}