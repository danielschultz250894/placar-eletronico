package com.placareletronico.placareletronico.api;

import com.placareletronico.placareletronico.domain.Team;
import com.placareletronico.placareletronico.testutil.JaxrsTestBootstrap;
import jakarta.persistence.EntityManager;
import jakarta.persistence.TypedQuery;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import java.util.Collections;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;

public class TimeResourceTest extends JaxrsTestBootstrap {

    @Test
    void shouldCreateTeam() {
        EntityManager em = Mockito.mock(EntityManager.class);
        @SuppressWarnings("unchecked")
        TypedQuery<Team> q = (TypedQuery<Team>) Mockito.mock(TypedQuery.class);
        Mockito.when(em.createQuery(anyString(), eq(Team.class))).thenReturn(q);
        Mockito.when(q.setParameter(anyString(), any())).thenReturn(q);
        Mockito.when(q.getResultList()).thenReturn(Collections.emptyList());

        TimeResource resource = new TimeResource();
        // inject EntityManager
        try {
            var f = TimeResource.class.getDeclaredField("em");
            f.setAccessible(true);
            f.set(resource, em);
        } catch (Exception e) { fail(e); }

        TimeResource.TimeRequest req = new TimeResource.TimeRequest();
        req.nome = "Time A";
        req.logo = "http://logo";

        var resp = resource.create(req);
        assertEquals(201, resp.getStatus());
        Mockito.verify(em).persist(any(Team.class));
    }
}


