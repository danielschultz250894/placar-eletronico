package com.placareletronico.placareletronico.api;

import com.placareletronico.placareletronico.domain.Team;
import com.placareletronico.placareletronico.infra.AmqpPublisher;
import com.placareletronico.placareletronico.infra.RedisClientProvider;
import com.placareletronico.placareletronico.testutil.JaxrsTestBootstrap;
import jakarta.persistence.EntityManager;
import jakarta.persistence.Query;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import redis.clients.jedis.Jedis;
import redis.clients.jedis.JedisPool;

import java.lang.reflect.Field;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

public class ScoreboardResourceTest extends JaxrsTestBootstrap {

    @Test
    void iniciar_shouldCreateScoreboardAndCache() throws Exception {
        EntityManager em = mock(EntityManager.class);
        Team t1 = new Team(); t1.setId(1L); t1.setNome("A");
        Team t2 = new Team(); t2.setId(2L); t2.setNome("B");
        when(em.find(eq(Team.class), eq(1L))).thenReturn(t1);
        when(em.find(eq(Team.class), eq(2L))).thenReturn(t2);
        Query q = mock(Query.class);
        when(em.createNativeQuery(startsWith("select sp_inicia_placar"))).thenReturn(q);
        when(q.setParameter(anyString(), any())).thenReturn(q);
        when(q.getSingleResult()).thenReturn("hash123");

        Jedis jedis = mock(Jedis.class);
        JedisPool pool = mock(JedisPool.class);
        when(pool.getResource()).thenReturn(jedis);
        RedisClientProvider redis = mock(RedisClientProvider.class);
        when(redis.getPool()).thenReturn(pool);

        ScoreboardResource r = new ScoreboardResource();
        setField(r, "em", em);
        setField(r, "publisher", mock(AmqpPublisher.class));
        setField(r, "redis", redis);

        ScoreboardResource.IniciarRequest req = new ScoreboardResource.IniciarRequest();
        req.timeDaCasaId = 1L;
        req.timeVisitanteId = 2L;
        var resp = r.iniciar(req);
        assertEquals(200, resp.getStatus());
        verify(jedis).set(eq("placar:hash123"), anyString());
    }

    @Test
    void pontuar_shouldPublishEvent() throws Exception {
        EntityManager em = mock(EntityManager.class);
        Query q = mock(Query.class);
        when(em.createNativeQuery(startsWith("call sp_atualiza_placar"))).thenReturn(q);
        when(q.setParameter(anyString(), any())).thenReturn(q);
        when(q.executeUpdate()).thenReturn(1);

        AmqpPublisher pub = mock(AmqpPublisher.class);
        ScoreboardResource r = new ScoreboardResource();
        setField(r, "em", em);
        setField(r, "publisher", pub);
        setField(r, "redis", mock(RedisClientProvider.class));

        ScoreboardResource.PontuarRequest req = new ScoreboardResource.PontuarRequest();
        req.lado = "CASA";
        req.delta = 2;
        var resp = r.pontuar("hash123", req);
        assertEquals(202, resp.getStatus());
        verify(pub, atLeastOnce()).publishToPlacarQueue(any());
    }

    @Test
    void getPlacar_shouldHitCacheFirst() throws Exception {
        Jedis jedis = mock(Jedis.class);
        when(jedis.get("placar:X")).thenReturn("{\"hash_id\":\"X\",\"status\":\"ATIVO\"}");
        JedisPool pool = mock(JedisPool.class);
        when(pool.getResource()).thenReturn(jedis);
        RedisClientProvider redis = mock(RedisClientProvider.class);
        when(redis.getPool()).thenReturn(pool);

        ScoreboardResource r = new ScoreboardResource();
        setField(r, "redis", redis);
        setField(r, "em", mock(EntityManager.class));
        setField(r, "publisher", mock(AmqpPublisher.class));

        var resp = r.getPlacar("X");
        assertEquals(200, resp.getStatus());
    }

    @Test
    void finalizar_shouldCallDbAndDeleteCache() throws Exception {
        EntityManager em = mock(EntityManager.class);
        Query q = mock(Query.class);
        when(em.createNativeQuery(startsWith("call sp_finaliza_placar"))).thenReturn(q);
        when(q.setParameter(anyString(), any())).thenReturn(q);
        when(q.executeUpdate()).thenReturn(1);

        Jedis jedis = mock(Jedis.class);
        JedisPool pool = mock(JedisPool.class);
        when(pool.getResource()).thenReturn(jedis);
        RedisClientProvider redis = mock(RedisClientProvider.class);
        when(redis.getPool()).thenReturn(pool);

        ScoreboardResource r = new ScoreboardResource();
        setField(r, "em", em);
        setField(r, "redis", redis);
        setField(r, "publisher", mock(AmqpPublisher.class));

        var resp = r.finalizar("hashX");
        assertEquals(204, resp.getStatus());
        verify(jedis).del("placar:hashX");
    }

    private static void setField(Object target, String name, Object value) throws Exception {
        Field f = target.getClass().getDeclaredField(name);
        f.setAccessible(true);
        f.set(target, value);
    }
}


