package com.placareletronico.placareletronico.infra;

import jakarta.annotation.PreDestroy;
import jakarta.enterprise.context.ApplicationScoped;
import redis.clients.jedis.JedisPool;
import redis.clients.jedis.JedisPoolConfig;

@ApplicationScoped
public class RedisClientProvider {

    private JedisPool pool;

    public synchronized JedisPool getPool() {
        if (pool == null) {
            String host = getEnv("REDIS_HOST", "redis");
            int port = Integer.parseInt(getEnv("REDIS_PORT", "6379"));
            JedisPoolConfig cfg = new JedisPoolConfig();
            cfg.setMaxTotal(10);
            pool = new JedisPool(cfg, host, port);
        }
        return pool;
    }

    @PreDestroy
    public void close() {
        if (pool != null) pool.close();
    }

    private static String getEnv(String key, String def) {
        String v = System.getenv(key);
        return v != null ? v : System.getProperty(key, def);
    }
}


