package com.placareletronico.placareletronico.api;

import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.stream.Collectors;

@Path("/openapi")
public class OpenApiResource {

    @GET
    @Produces(MediaType.APPLICATION_JSON)
    public String openapi() {
        InputStream is = OpenApiResource.class.getClassLoader().getResourceAsStream("openapi.json");
        if (is == null) {
            return "{\"openapi\":\"3.0.1\",\"info\":{\"title\":\"API\",\"version\":\"1.0.0\"}}";
        }
        try (BufferedReader br = new BufferedReader(new InputStreamReader(is, StandardCharsets.UTF_8))) {
            return br.lines().collect(Collectors.joining("\n"));
        } catch (Exception e) {
            return "{\"openapi\":\"3.0.1\",\"info\":{\"title\":\"API\",\"version\":\"1.0.0\"}}";
        }
    }
}


