package com.placareletronico.placareletronico.api;

import com.placareletronico.placareletronico.domain.Team;
import jakarta.inject.Inject;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.transaction.Transactional;
import jakarta.validation.constraints.NotBlank;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;

import java.net.URI;
import java.util.List;
import java.util.Map;

@Path("/time")
@Consumes(MediaType.APPLICATION_JSON)
@Produces(MediaType.APPLICATION_JSON)
public class TimeResource {

    @PersistenceContext
    EntityManager em;

    public static class TimeRequest {
        public @NotBlank String nome;
        public String logo; // URL ou Base64
    }

    @POST
    @Transactional
    public Response create(TimeRequest req) {
        if (req == null || req.nome == null || req.nome.isBlank()) {
            return Response.status(Response.Status.BAD_REQUEST).entity(Map.of("error", "Nome é obrigatório")).build();
        }
        boolean exists = !em.createQuery("select t from Team t where t.nome = :n", Team.class)
                .setParameter("n", req.nome)
                .getResultList().isEmpty();
        if (exists) {
            return Response.status(Response.Status.CONFLICT).entity(Map.of("error", "Nome já existe")).build();
        }
        Team t = new Team();
        t.setNome(req.nome);
        t.setLogo(req.logo);
        em.persist(t);
        return Response.created(URI.create("/api/time/" + t.getId())).entity(t).build();
    }

    @GET
    public List<Team> list() {
        return em.createQuery("select t from Team t order by t.id", Team.class).getResultList();
    }

    @GET
    @Path("/{id}")
    public Response get(@PathParam("id") Long id) {
        Team t = em.find(Team.class, id);
        if (t == null) return Response.status(Response.Status.NOT_FOUND).build();
        return Response.ok(t).build();
    }

    @PUT
    @Path("/{id}")
    @Transactional
    public Response update(@PathParam("id") Long id, TimeRequest req) {
        Team t = em.find(Team.class, id);
        if (t == null) return Response.status(Response.Status.NOT_FOUND).build();
        if (req.nome != null && !req.nome.isBlank() && !req.nome.equals(t.getNome())) {
            boolean exists = !em.createQuery("select t from Team t where t.nome = :n and t.id <> :id", Team.class)
                    .setParameter("n", req.nome)
                    .setParameter("id", id)
                    .getResultList().isEmpty();
            if (exists) {
                return Response.status(Response.Status.CONFLICT).entity(Map.of("error", "Nome já existe")).build();
            }
            t.setNome(req.nome);
        }
        if (req.logo != null) {
            t.setLogo(req.logo);
        }
        em.merge(t);
        return Response.ok(t).build();
    }

    @DELETE
    @Path("/{id}")
    @Transactional
    public Response delete(@PathParam("id") Long id) {
        Team t = em.find(Team.class, id);
        if (t == null) return Response.status(Response.Status.NOT_FOUND).build();
        em.remove(t);
        return Response.noContent().build();
    }
}


