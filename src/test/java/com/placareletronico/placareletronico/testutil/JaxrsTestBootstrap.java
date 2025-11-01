package com.placareletronico.placareletronico.testutil;

public abstract class JaxrsTestBootstrap {
    static {
        try {
            // Força o RuntimeDelegate do Jersey para os testes unitários
            jakarta.ws.rs.ext.RuntimeDelegate.setInstance(new org.glassfish.jersey.internal.RuntimeDelegateImpl());
        } catch (Throwable ignored) {
        }
    }
}


