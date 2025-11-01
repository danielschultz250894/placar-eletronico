package com.placareletronico.placareletronico.security;

import io.jsonwebtoken.Claims;
import jakarta.annotation.Priority;
import jakarta.inject.Inject;
import jakarta.ws.rs.Priorities;
import jakarta.ws.rs.container.ContainerRequestContext;
import jakarta.ws.rs.container.ContainerRequestFilter;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.ext.Provider;

import java.io.IOException;
import java.security.Principal;
import java.util.HashSet;
import java.util.Set;

@Provider
@Priority(Priorities.AUTHENTICATION)
public class JwtAuthFilter implements ContainerRequestFilter {

    private static final Set<String> PUBLIC_PATHS = new HashSet<>();
    static {
        // Endpoints públicos de autenticação (com e sem prefixo /api)
        PUBLIC_PATHS.add("/auth/login");
        PUBLIC_PATHS.add("/auth/register");
        PUBLIC_PATHS.add("/api/auth/login");
        PUBLIC_PATHS.add("/api/auth/register");
        // OpenAPI/Swagger - aceitar tanto com quanto sem prefixo /api
        PUBLIC_PATHS.add("/openapi");
        PUBLIC_PATHS.add("/openapi.json");
        PUBLIC_PATHS.add("/swagger-ui");
        PUBLIC_PATHS.add("/swagger-ui/");
        PUBLIC_PATHS.add("/api/openapi");
        PUBLIC_PATHS.add("/api/openapi.json");
        PUBLIC_PATHS.add("/api/swagger-ui");
        PUBLIC_PATHS.add("/api/swagger-ui/");
    }

    @Inject
    JwtService jwtService;

    @Override
    public void filter(ContainerRequestContext requestContext) throws IOException {
        String path = requestContext.getUriInfo().getPath();
        String absolutePath = "/" + path;
        boolean isPublic = PUBLIC_PATHS.stream().anyMatch(absolutePath::startsWith);
        if (isPublic) {
            return;
        }

        String authHeader = requestContext.getHeaderString("Authorization");
        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            abort(requestContext);
            return;
        }
        String token = authHeader.substring("Bearer ".length());
        try {
            Claims claims = jwtService.parseToken(token);
            final String username = claims.getSubject();
            requestContext.setSecurityContext(new jakarta.ws.rs.core.SecurityContext() {
                @Override
                public Principal getUserPrincipal() {
                    return () -> username;
                }

                @Override
                public boolean isUserInRole(String role) {
                    return true; // simplificado
                }

                @Override
                public boolean isSecure() {
                    return false;
                }

                @Override
                public String getAuthenticationScheme() {
                    return "Bearer";
                }
            });
        } catch (Exception e) {
            abort(requestContext);
        }
    }

    private void abort(ContainerRequestContext ctx) {
        ctx.abortWith(Response.status(Response.Status.UNAUTHORIZED).entity("Unauthorized").build());
    }
}


