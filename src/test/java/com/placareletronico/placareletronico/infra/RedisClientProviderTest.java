package com.placareletronico.placareletronico.infra;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

public class RedisClientProviderTest {

    @Test
    void shouldCreateSinglePoolInstance() {
        System.setProperty("REDIS_HOST", "localhost");
        System.setProperty("REDIS_PORT", "6379");
        RedisClientProvider provider = new RedisClientProvider();
        var p1 = provider.getPool();
        var p2 = provider.getPool();
        assertNotNull(p1);
        assertSame(p1, p2);
        provider.close();
    }
}


