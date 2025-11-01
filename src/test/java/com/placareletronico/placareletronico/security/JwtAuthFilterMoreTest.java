package com.placareletronico.placareletronico.security;

import com.placareletronico.placareletronico.testutil.JaxrsTestBootstrap;
import jakarta.ws.rs.container.ContainerRequestContext;
import jakarta.ws.rs.core.SecurityContext;
import jakarta.ws.rs.core.UriInfo;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import java.lang.reflect.Field;

import static org.mockito.Mockito.*;

public class JwtAuthFilterMoreTest extends JaxrsTestBootstrap {

    @Test
    void shouldSkipPublicPaths() throws Exception {
        JwtAuthFilter filter = new JwtAuthFilter();
        ContainerRequestContext ctx = mock(ContainerRequestContext.class);
        UriInfo uriInfo = mock(UriInfo.class);
        when(uriInfo.getPath()).thenReturn("api/auth/login");
        when(ctx.getUriInfo()).thenReturn(uriInfo);
        filter.filter(ctx);
        verify(ctx, never()).abortWith(any());
    }

    @Test
    void shouldSetSecurityContextWithValidToken() throws Exception {
        JwtAuthFilter filter = new JwtAuthFilter();
        JwtService jwt = new JwtService();
        setField(jwt, "secret", "super-secret-key-32-chars-minimum-123456");
        setField(jwt, "issuer", "test");
        setField(jwt, "expirationMinutes", 60);
        setField(filter, "jwtService", jwt);

        String token = jwt.generateToken("bob", java.util.Map.of());

        ContainerRequestContext ctx = mock(ContainerRequestContext.class);
        UriInfo uriInfo = mock(UriInfo.class);
        when(uriInfo.getPath()).thenReturn("api/time");
        when(ctx.getUriInfo()).thenReturn(uriInfo);
        when(ctx.getHeaderString("Authorization")).thenReturn("Bearer " + token);

        filter.filter(ctx);
        verify(ctx).setSecurityContext(any(SecurityContext.class));
    }

    private static void setField(Object target, String name, Object value) throws Exception {
        Field f = target.getClass().getDeclaredField(name);
        f.setAccessible(true);
        f.set(target, value);
    }
}


