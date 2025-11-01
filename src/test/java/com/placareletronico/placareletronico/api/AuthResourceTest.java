package com.placareletronico.placareletronico.api;

import com.placareletronico.placareletronico.domain.AppUser;
import com.placareletronico.placareletronico.security.JwtService;
import com.placareletronico.placareletronico.testutil.JaxrsTestBootstrap;
import jakarta.persistence.EntityManager;
import jakarta.persistence.NoResultException;
import jakarta.persistence.TypedQuery;
import org.junit.jupiter.api.Test;
import org.mindrot.jbcrypt.BCrypt;
import org.mockito.Mockito;

import java.lang.reflect.Field;
import java.util.Collections;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;

public class AuthResourceTest extends JaxrsTestBootstrap {

    @Test
    void register_shouldCreateUser_whenNewUsername() throws Exception {
        EntityManager em = Mockito.mock(EntityManager.class);
        @SuppressWarnings("unchecked")
        TypedQuery<AppUser> q = (TypedQuery<AppUser>) Mockito.mock(TypedQuery.class);
        Mockito.when(em.createQuery(anyString(), eq(AppUser.class))).thenReturn(q);
        Mockito.when(q.setParameter(anyString(), any())).thenReturn(q);
        Mockito.when(q.getResultList()).thenReturn(Collections.emptyList());

        AuthResource r = new AuthResource();
        setField(r, "em", em);
        setField(r, "jwtService", new JwtService());

        AuthResource.AuthRequest req = new AuthResource.AuthRequest();
        req.username = "alice";
        req.password = "secret";
        var resp = r.register(req);
        assertEquals(201, resp.getStatus());
        Mockito.verify(em).persist(any(AppUser.class));
    }

    @Test
    void register_shouldConflict_whenUsernameExists() throws Exception {
        EntityManager em = Mockito.mock(EntityManager.class);
        @SuppressWarnings("unchecked")
        TypedQuery<AppUser> q = (TypedQuery<AppUser>) Mockito.mock(TypedQuery.class);
        Mockito.when(em.createQuery(anyString(), eq(AppUser.class))).thenReturn(q);
        Mockito.when(q.setParameter(anyString(), any())).thenReturn(q);
        Mockito.when(q.getResultList()).thenReturn(List.of(new AppUser()));

        AuthResource r = new AuthResource();
        setField(r, "em", em);
        AuthResource.AuthRequest req = new AuthResource.AuthRequest();
        req.username = "alice";
        req.password = "secret";
        var resp = r.register(req);
        assertEquals(409, resp.getStatus());
    }

    @Test
    void login_shouldReturnToken_whenCredentialsValid() throws Exception {
        EntityManager em = Mockito.mock(EntityManager.class);
        @SuppressWarnings("unchecked")
        TypedQuery<AppUser> q = (TypedQuery<AppUser>) Mockito.mock(TypedQuery.class);
        Mockito.when(em.createQuery(anyString(), eq(AppUser.class))).thenReturn(q);
        Mockito.when(q.setParameter(anyString(), any())).thenReturn(q);
        AppUser user = new AppUser();
        user.setUsername("alice");
        user.setPasswordHash(BCrypt.hashpw("secret", BCrypt.gensalt()));
        Mockito.when(q.getSingleResult()).thenReturn(user);

        JwtService jwt = new JwtService();
        setField(jwt, "secret", "super-secret-key-32-chars-minimum-123456");
        setField(jwt, "issuer", "test");
        setField(jwt, "expirationMinutes", 60);

        AuthResource r = new AuthResource();
        setField(r, "em", em);
        setField(r, "jwtService", jwt);

        AuthResource.AuthRequest req = new AuthResource.AuthRequest();
        req.username = "alice";
        req.password = "secret";
        var resp = r.login(req);
        assertEquals(200, resp.getStatus());
        Map<?,?> body = (Map<?,?>) resp.getEntity();
        assertTrue(body.containsKey("token"));
        assertNotNull(body.get("token"));
    }

    @Test
    void login_should401_whenUserNotFound() throws Exception {
        EntityManager em = Mockito.mock(EntityManager.class);
        @SuppressWarnings("unchecked")
        TypedQuery<AppUser> q = (TypedQuery<AppUser>) Mockito.mock(TypedQuery.class);
        Mockito.when(em.createQuery(anyString(), eq(AppUser.class))).thenReturn(q);
        Mockito.when(q.setParameter(anyString(), any())).thenReturn(q);
        Mockito.when(q.getSingleResult()).thenThrow(new NoResultException());

        AuthResource r = new AuthResource();
        setField(r, "em", em);
        AuthResource.AuthRequest req = new AuthResource.AuthRequest();
        req.username = "notfound";
        req.password = "x";
        var resp = r.login(req);
        assertEquals(401, resp.getStatus());
    }

    @Test
    void login_should401_whenWrongPassword() throws Exception {
        EntityManager em = Mockito.mock(EntityManager.class);
        @SuppressWarnings("unchecked")
        TypedQuery<AppUser> q = (TypedQuery<AppUser>) Mockito.mock(TypedQuery.class);
        Mockito.when(em.createQuery(anyString(), eq(AppUser.class))).thenReturn(q);
        Mockito.when(q.setParameter(anyString(), any())).thenReturn(q);
        AppUser user = new AppUser();
        user.setUsername("alice");
        user.setPasswordHash(BCrypt.hashpw("secret", BCrypt.gensalt()));
        Mockito.when(q.getSingleResult()).thenReturn(user);

        AuthResource r = new AuthResource();
        setField(r, "em", em);
        AuthResource.AuthRequest req = new AuthResource.AuthRequest();
        req.username = "alice";
        req.password = "wrong";
        var resp = r.login(req);
        assertEquals(401, resp.getStatus());
    }

    private static void setField(Object target, String name, Object value) throws Exception {
        Field f = target.getClass().getDeclaredField(name);
        f.setAccessible(true);
        f.set(target, value);
    }
}


