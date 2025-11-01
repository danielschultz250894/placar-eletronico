package com.placareletronico.placareletronico.security;

import com.placareletronico.placareletronico.testutil.JaxrsTestBootstrap;
import jakarta.ws.rs.container.ContainerRequestContext;
import jakarta.ws.rs.core.UriInfo;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import static org.mockito.Mockito.*;

public class JwtAuthFilterTest extends JaxrsTestBootstrap {

    @Test
    void shouldAbortWhenNoAuthorizationHeader() throws Exception {
        JwtAuthFilter filter = new JwtAuthFilter();
        ContainerRequestContext ctx = mock(ContainerRequestContext.class);
        UriInfo uriInfo = mock(UriInfo.class);
        when(uriInfo.getPath()).thenReturn("api/time");
        when(ctx.getUriInfo()).thenReturn(uriInfo);

        filter.filter(ctx);
        verify(ctx).abortWith(any());
    }
}


