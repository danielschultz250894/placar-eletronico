package com.placareletronico.placareletronico.api;

import com.placareletronico.placareletronico.domain.Team;
import com.placareletronico.placareletronico.infra.AmqpPublisher;
import com.placareletronico.placareletronico.infra.RedisClientProvider;
import jakarta.inject.Inject;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.transaction.Transactional;
import jakarta.validation.constraints.NotNull;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import org.json.JSONObject;
import redis.clients.jedis.Jedis;

import java.util.Map;

@Path("/placar")
@Consumes(MediaType.APPLICATION_JSON)
@Produces(MediaType.APPLICATION_JSON)
public class ScoreboardResource {

    @PersistenceContext
    EntityManager em;

    @Inject
    AmqpPublisher publisher;

    @Inject
    RedisClientProvider redis;

    public static class IniciarRequest {
        public @NotNull Long timeDaCasaId;
        public @NotNull Long timeVisitanteId;
    }

    @POST
    @Path("/iniciar")
    @Transactional
    public Response iniciar(IniciarRequest req) {
        Team casa = em.find(Team.class, req.timeDaCasaId);
        Team visit = em.find(Team.class, req.timeVisitanteId);
        if (casa == null || visit == null) {
            return Response.status(Response.Status.BAD_REQUEST).entity(Map.of("error", "Times inválidos")).build();
        }
        JSONObject jCasa = new JSONObject();
        jCasa.put("id", casa.getId());
        jCasa.put("nome", casa.getNome());
        jCasa.put("logo", casa.getLogo() != null ? casa.getLogo() : org.json.JSONObject.NULL);
        jCasa.put("pontos", 0);
        JSONObject jVisit = new JSONObject();
        jVisit.put("id", visit.getId());
        jVisit.put("nome", visit.getNome());
        jVisit.put("logo", visit.getLogo() != null ? visit.getLogo() : org.json.JSONObject.NULL);
        jVisit.put("pontos", 0);
        String hash = (String) em.createNativeQuery("select sp_inicia_placar(?1::jsonb, ?2::jsonb)")
                .setParameter(1, jCasa.toString())
                .setParameter(2, jVisit.toString())
                .getSingleResult();
        JSONObject payload = new JSONObject();
        payload.put("hash_id", hash);
        payload.put("time_da_casa", jCasa);
        payload.put("time_visitante", jVisit);
        payload.put("status", "ATIVO");
        try (Jedis jedis = redis.getPool().getResource()) {
            jedis.set("placar:" + hash, payload.toString());
        }
        return Response.ok(Map.of("hash_id", hash, "status", "ATIVO")).build();
    }

    public static class PontuarRequest {
        public String lado; // CASA ou VISITANTE
        public int pontos = 1; // quantidade a somar
    }

    @POST
    @Path("/pontuar/{hash_id}")
    @Transactional
    public Response pontuar(@PathParam("hash_id") String hashId, PontuarRequest req) {
        if (req == null || req.lado == null || (!req.lado.equals("CASA") && !req.lado.equals("VISITANTE"))) {
            return Response.status(Response.Status.BAD_REQUEST).entity(Map.of("error", "Lado inválido")).build();
        }
        em.createNativeQuery("call sp_atualiza_placar(?1, ?2, ?3)")
                .setParameter(1, hashId)
                .setParameter(2, req.lado.equals("CASA") ? "CASA" : "VISITANTE")
                .setParameter(3, req.pontos)
                .executeUpdate();
        // Evita cache staleness: remove cache para forçar reconstrução imediata
        try (Jedis jedis = redis.getPool().getResource()) {
            jedis.del("placar:" + hashId);
        }
        try {
            JSONObject event = new JSONObject();
            event.put("event", "pontuar");
            event.put("hash_id", hashId);
            event.put("lado", req.lado);
            event.put("pontos", req.pontos);
            publisher.publishToPlacarQueue(event.toString().getBytes());
        } catch (Exception e) {
            e.printStackTrace();
        }
        return Response.accepted().build();
    }

    @GET
    @Path("/{hash_id}")
    public Response getPlacar(@PathParam("hash_id") String hashId) {
        String key = "placar:" + hashId;
        try (Jedis jedis = redis.getPool().getResource()) {
            String cached = jedis.get(key);
            if (cached != null) {
                return Response.ok(new JSONObject(cached).toMap()).build();
            }
        }
        Object[] row;
        try {
            row = (Object[]) em.createNativeQuery("select time_da_casa, time_visitante, status from placar where hash_id = ?1")
                    .setParameter(1, hashId)
                    .getSingleResult();
        } catch (Exception e) {
            return Response.status(Response.Status.NOT_FOUND).build();
        }
        JSONObject payload = new JSONObject();
        payload.put("hash_id", hashId);
        payload.put("time_da_casa", new JSONObject(row[0].toString()));
        payload.put("time_visitante", new JSONObject(row[1].toString()));
        payload.put("status", row[2].toString());
        try (Jedis jedis = redis.getPool().getResource()) {
            jedis.set(key, payload.toString());
        }
        return Response.ok(payload.toMap()).build();
    }

    @DELETE
    @Path("/{hash_id}")
    @Transactional
    public Response finalizar(@PathParam("hash_id") String hashId) {
        em.createNativeQuery("call sp_finaliza_placar(?1)")
                .setParameter(1, hashId)
                .executeUpdate();
        try (Jedis jedis = redis.getPool().getResource()) {
            jedis.del("placar:" + hashId);
        }
        return Response.noContent().build();
    }
}


