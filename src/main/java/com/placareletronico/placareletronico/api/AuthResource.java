package com.placareletronico.placareletronico.api;

import com.placareletronico.placareletronico.domain.AppUser;
import com.placareletronico.placareletronico.security.JwtService;
import jakarta.inject.Inject;
import jakarta.persistence.EntityManager;
import jakarta.persistence.NoResultException;
import jakarta.persistence.PersistenceContext;
import jakarta.transaction.Transactional;
import jakarta.validation.constraints.NotBlank;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import org.mindrot.jbcrypt.BCrypt;

import java.util.HashMap;
import java.util.Map;

@Path("/auth")
@Consumes(MediaType.APPLICATION_JSON)
@Produces(MediaType.APPLICATION_JSON)
public class AuthResource {

    @PersistenceContext
    EntityManager em;

    @Inject
    JwtService jwtService;

    public static class AuthRequest {
        public @NotBlank String username;
        public @NotBlank String password;
    }

    @POST
    @Path("/register")
    @Transactional
    public Response register(AuthRequest req) {
        if (req == null || req.username == null || req.password == null) {
            return Response.status(Response.Status.BAD_REQUEST).entity(Map.of("error", "Dados inválidos")).build();
        }
        boolean exists = !em.createQuery("select u from AppUser u where u.username = :u", AppUser.class)
                .setParameter("u", req.username)
                .getResultList().isEmpty();
        if (exists) {
            return Response.status(Response.Status.CONFLICT).entity(Map.of("error", "Usuário já existe")).build();
        }
        AppUser u = new AppUser();
        u.setUsername(req.username);
        u.setPasswordHash(BCrypt.hashpw(req.password, BCrypt.gensalt()));
        em.persist(u);
        Map<String, Object> body = new java.util.HashMap<>();
        body.put("username", u.getUsername());
        if (u.getId() != null) {
            body.put("id", u.getId());
        }
        return Response.status(Response.Status.CREATED).entity(body).build();
    }

    @POST
    @Path("/login")
    public Response login(AuthRequest req) {
        if (req == null || req.username == null || req.password == null) {
            return Response.status(Response.Status.BAD_REQUEST).entity(Map.of("error", "Dados inválidos")).build();
        }
        AppUser user;
        try {
            user = em.createQuery("select u from AppUser u where u.username = :u", AppUser.class)
                    .setParameter("u", req.username)
                    .getSingleResult();
        } catch (NoResultException e) {
            return Response.status(Response.Status.UNAUTHORIZED).entity(Map.of("error", "Credenciais inválidas")).build();
        }
        if (!BCrypt.checkpw(req.password, user.getPasswordHash())) {
            return Response.status(Response.Status.UNAUTHORIZED).entity(Map.of("error", "Credenciais inválidas")).build();
        }
        Map<String, Object> claims = new HashMap<>();
        claims.put("uid", user.getId());
        String token = jwtService.generateToken(user.getUsername(), claims);
        return Response.ok(Map.of("token", token, "token_type", "Bearer")).build();
    }
}


