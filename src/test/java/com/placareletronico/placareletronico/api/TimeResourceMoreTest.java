package com.placareletronico.placareletronico.api;

import com.placareletronico.placareletronico.domain.Team;
import com.placareletronico.placareletronico.testutil.JaxrsTestBootstrap;
import jakarta.persistence.EntityManager;
import jakarta.persistence.TypedQuery;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import java.lang.reflect.Field;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

public class TimeResourceMoreTest extends JaxrsTestBootstrap {

    @Test
    void get_should404_whenNotFound() throws Exception {
        EntityManager em = mock(EntityManager.class);
        when(em.find(eq(Team.class), anyLong())).thenReturn(null);
        TimeResource r = new TimeResource();
        setField(r, "em", em);
        var resp = r.get(99L);
        assertEquals(404, resp.getStatus());
    }

    @Test
    void update_should409_whenNameConflicts() throws Exception {
        EntityManager em = mock(EntityManager.class);
        Team t = new Team(); t.setId(1L); t.setNome("A");
        when(em.find(eq(Team.class), eq(1L))).thenReturn(t);
        @SuppressWarnings("unchecked")
        TypedQuery<Team> q = (TypedQuery<Team>) Mockito.mock(TypedQuery.class);
        when(em.createQuery(anyString(), eq(Team.class))).thenReturn(q);
        when(q.setParameter(anyString(), any())).thenReturn(q);
        when(q.getResultList()).thenReturn(List.of(new Team()));

        TimeResource r = new TimeResource();
        setField(r, "em", em);
        TimeResource.TimeRequest req = new TimeResource.TimeRequest();
        req.nome = "B";
        var resp = r.update(1L, req);
        assertEquals(409, resp.getStatus());
    }

    @Test
    void delete_should404_whenNotFound() throws Exception {
        EntityManager em = mock(EntityManager.class);
        when(em.find(eq(Team.class), anyLong())).thenReturn(null);
        TimeResource r = new TimeResource();
        setField(r, "em", em);
        var resp = r.delete(42L);
        assertEquals(404, resp.getStatus());
    }

    private static void setField(Object target, String name, Object value) throws Exception {
        Field f = target.getClass().getDeclaredField(name);
        f.setAccessible(true);
        f.set(target, value);
    }
}


