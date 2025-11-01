package com.placareletronico.placareletronico.infra;

import com.rabbitmq.client.*;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import jakarta.ejb.Singleton;
import jakarta.ejb.Startup;
import jakarta.inject.Inject;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.json.JSONObject;
import redis.clients.jedis.Jedis;

@Singleton
@Startup
public class AmqpConsumer {

    @Inject RedisClientProvider redisProvider;

    @PersistenceContext EntityManager em;

    private Connection connection;
    private Channel channel;

    @PostConstruct
    public void start() {
        try {
            String host = getEnv("RABBITMQ_HOST", "rabbitmq");
            int port = Integer.parseInt(getEnv("RABBITMQ_PORT", "5672"));
            String user = getEnv("RABBITMQ_USER", "guest");
            String password = getEnv("RABBITMQ_PASSWORD", "guest");
            String placarQueue = getEnv("RABBITMQ_QUEUE_PLACAR", "placar_eventos");
            ConnectionFactory factory = new ConnectionFactory();
            factory.setHost(host);
            factory.setPort(port);
            factory.setUsername(user);
            factory.setPassword(password);
            connection = factory.newConnection();
            channel = connection.createChannel();
            channel.queueDeclare(placarQueue, true, false, false, null);

            DeliverCallback deliverCallback = (consumerTag, delivery) -> {
                String msg = new String(delivery.getBody());
                try {
                    JSONObject json = new JSONObject(msg);
                    String hashId = json.getString("hash_id");
                    Object[] row = (Object[]) em.createNativeQuery(
                            "select time_da_casa, time_visitante, status from placar where hash_id = :h")
                            .setParameter("h", hashId)
                            .getSingleResult();
                    JSONObject cache = new JSONObject();
                    cache.put("hash_id", hashId);
                    cache.put("time_da_casa", new JSONObject(row[0].toString()));
                    cache.put("time_visitante", new JSONObject(row[1].toString()));
                    cache.put("status", row[2].toString());
                    try (Jedis jedis = redisProvider.getPool().getResource()) {
                        jedis.set("placar:" + hashId, cache.toString());
                    }
                } catch (Exception e) {
                    e.printStackTrace();
                }
            };
            channel.basicConsume(placarQueue, true, deliverCallback, consumerTag -> {});
        } catch (Exception ignored) {
            // não derruba o deploy; quando RabbitMQ estiver disponível, reinicie o app se necessário
        }
    }

    @PreDestroy
    public void stop() {
        try { if (channel != null) channel.close(); } catch (Exception ignored) {}
        try { if (connection != null) connection.close(); } catch (Exception ignored) {}
    }

    private static String getEnv(String key, String def) {
        String v = System.getenv(key);
        return v != null ? v : System.getProperty(key, def);
    }
}


