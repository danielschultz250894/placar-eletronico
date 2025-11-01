package com.placareletronico.placareletronico.infra;

import com.rabbitmq.client.Channel;
import com.rabbitmq.client.Connection;
import com.rabbitmq.client.ConnectionFactory;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import jakarta.enterprise.context.ApplicationScoped;

@ApplicationScoped
public class AmqpPublisher {

    private String placarQueue;
    private Connection connection;
    private Channel channel;

    @PostConstruct
    public void init() {
        placarQueue = getEnv("RABBITMQ_QUEUE_PLACAR", "placar_eventos");
        // tentativa best-effort; falhas não derrubam o deploy
        tryConnect();
    }

    public synchronized void publishToPlacarQueue(byte[] body) throws Exception {
        if (channel == null || !channel.isOpen()) {
            tryConnect();
        }
        if (channel != null && channel.isOpen()) {
            channel.basicPublish("", placarQueue, null, body);
        }
    }

    @PreDestroy
    public void close() {
        try { if (channel != null) channel.close(); } catch (Exception ignored) {}
        try { if (connection != null) connection.close(); } catch (Exception ignored) {}
    }

    private static String getEnv(String key, String def) {
        String v = System.getenv(key);
        return v != null ? v : System.getProperty(key, def);
    }

    private void tryConnect() {
        try {
            String host = getEnv("RABBITMQ_HOST", "rabbitmq");
            int port = Integer.parseInt(getEnv("RABBITMQ_PORT", "5672"));
            String user = getEnv("RABBITMQ_USER", "guest");
            String password = getEnv("RABBITMQ_PASSWORD", "guest");
            ConnectionFactory factory = new ConnectionFactory();
            factory.setHost(host);
            factory.setPort(port);
            factory.setUsername(user);
            factory.setPassword(password);
            this.connection = factory.newConnection();
            this.channel = connection.createChannel();
            channel.queueDeclare(placarQueue, true, false, false, null);
        } catch (Exception ignored) {
            // não falha o deploy; próxima publicação tenta reconectar
        }
    }
}


