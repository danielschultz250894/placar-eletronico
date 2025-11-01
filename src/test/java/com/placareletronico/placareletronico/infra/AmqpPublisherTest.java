package com.placareletronico.placareletronico.infra;

import com.rabbitmq.client.Channel;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Field;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

public class AmqpPublisherTest {

    @Test
    void shouldPublishToQueue() throws Exception {
        AmqpPublisher pub = new AmqpPublisher();
        Channel ch = mock(Channel.class);
        setField(pub, "channel", ch);
        setField(pub, "placarQueue", "placar_eventos");
        pub.publishToPlacarQueue("msg".getBytes());
        verify(ch).basicPublish(eq(""), eq("placar_eventos"), isNull(), any());
    }

    private static void setField(Object target, String name, Object value) throws Exception {
        Field f = target.getClass().getDeclaredField(name);
        f.setAccessible(true);
        f.set(target, value);
    }
}


