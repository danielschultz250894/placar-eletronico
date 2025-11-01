package com.placareletronico.placareletronico.it;

import io.restassured.RestAssured;
import org.junit.jupiter.api.*;
import org.testcontainers.containers.*;
import org.testcontainers.containers.wait.strategy.Wait;
import org.testcontainers.images.builder.ImageFromDockerfile;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.utility.DockerImageName;

import java.nio.file.Paths;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.*;

@Testcontainers
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
public class FullStackIT {

    static final Network network = Network.newNetwork();

    @Container
    static final PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>(DockerImageName.parse("postgres:16"))
            .withDatabaseName("placar")
            .withUsername("placar")
            .withPassword("placar")
            .withNetwork(network)
            .withNetworkAliases("db");

    @Container
    static final GenericContainer<?> redis = new GenericContainer<>(DockerImageName.parse("redis:7"))
            .withExposedPorts(6379)
            .withNetwork(network)
            .withNetworkAliases("redis");

    @Container
    static final RabbitMQContainer rabbit = new RabbitMQContainer(DockerImageName.parse("rabbitmq:3.13-management"))
            .withNetwork(network)
            .withNetworkAliases("rabbitmq");

    static GenericContainer<?> app;

    @BeforeAll
    static void startApp() {
        // constrói imagem do Dockerfile do projeto (usa target/placareletronico.war já empacotado)
        ImageFromDockerfile image = new ImageFromDockerfile()
                .withDockerfile(Paths.get("Dockerfile"))
                .withFileFromPath(".", Paths.get("."));

        app = new GenericContainer<>(image)
                .withExposedPorts(8080)
                .withNetwork(network)
                .withEnv("DB_HOST", "db")
                .withEnv("DB_PORT", "5432")
                .withEnv("DB_NAME", "placar")
                .withEnv("DB_USER", "placar")
                .withEnv("DB_PASSWORD", "placar")
                .withEnv("RABBITMQ_HOST", "rabbitmq")
                .withEnv("RABBITMQ_PORT", String.valueOf(5672))
                .withEnv("RABBITMQ_USER", "guest")
                .withEnv("RABBITMQ_PASSWORD", "guest")
                .withEnv("REDIS_HOST", "redis")
                .withEnv("REDIS_PORT", String.valueOf(6379))
                .waitingFor(Wait.forHttp("/api/swagger-ui").forStatusCode(200).withStartupTimeout(java.time.Duration.ofMinutes(3)));
        app.start();

        RestAssured.baseURI = "http://" + app.getHost();
        RestAssured.port = app.getMappedPort(8080);
    }

    static String token;
    static Long timeA;
    static Long timeB;
    static String hashId;

    @Test
    @Order(1)
    void shouldRegisterAndLogin() {
        given().contentType("application/json")
                .body("{\"username\":\"ituser\",\"password\":\"secret\"}")
                .when().post("/api/auth/register")
                .then().statusCode(anyOf(is(201), is(409))); // já pode existir de execuções anteriores

        token = given().contentType("application/json")
                .body("{\"username\":\"ituser\",\"password\":\"secret\"}")
                .when().post("/api/auth/login")
                .then().statusCode(200).extract().path("token");
    }

    @Test
    @Order(2)
    void shouldCreateTeams() {
        timeA = given().header("Authorization", "Bearer " + token)
                .contentType("application/json")
                .body("{\"nome\":\"Time IT A\",\"logo\":\"http://a\"}")
                .when().post("/api/time")
                .then().statusCode(201).extract().path("id");
        timeB = given().header("Authorization", "Bearer " + token)
                .contentType("application/json")
                .body("{\"nome\":\"Time IT B\",\"logo\":\"http://b\"}")
                .when().post("/api/time")
                .then().statusCode(201).extract().path("id");
    }

    @Test
    @Order(3)
    void shouldStartScoreboard() {
        hashId = given().header("Authorization", "Bearer " + token)
                .contentType("application/json")
                .body("{\"timeDaCasaId\":" + timeA + ",\"timeVisitanteId\":" + timeB + "}")
                .when().post("/api/placar/iniciar")
                .then().statusCode(200).extract().path("hash_id");
    }

    @Test
    @Order(4)
    void shouldScoreAndUpdateCache() throws InterruptedException {
        given().header("Authorization", "Bearer " + token)
                .contentType("application/json")
                .body("{\"lado\":\"CASA\",\"delta\":2}")
                .when().post("/api/placar/pontuar/" + hashId)
                .then().statusCode(202);
        // aguarda consumidor atualizar o Redis
        Thread.sleep(1500);
        given().header("Authorization", "Bearer " + token)
                .when().get("/api/placar/" + hashId)
                .then().statusCode(200).body("hash_id", is(hashId));
    }

    @Test
    @Order(5)
    void shouldFinalize() {
        given().header("Authorization", "Bearer " + token)
                .when().delete("/api/placar/" + hashId)
                .then().statusCode(204);
    }
}
