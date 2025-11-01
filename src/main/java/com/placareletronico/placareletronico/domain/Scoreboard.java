package com.placareletronico.placareletronico.domain;

import jakarta.persistence.*;
import java.time.OffsetDateTime;

@Entity
@Table(name = "placar")
public class Scoreboard {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "hash_id", nullable = false, unique = true, length = 64)
    private String hashId;

    @Lob
    @Column(name = "time_da_casa", nullable = false)
    private String timeDaCasaJson;

    @Lob
    @Column(name = "time_visitante", nullable = false)
    private String timeVisitanteJson;

    @Column(name = "data_inicio", nullable = false)
    private OffsetDateTime dataInicio;

    @Column(nullable = false, length = 20)
    private String status; // ATIVO / FINALIZADO

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getHashId() {
        return hashId;
    }

    public void setHashId(String hashId) {
        this.hashId = hashId;
    }

    public String getTimeDaCasaJson() {
        return timeDaCasaJson;
    }

    public void setTimeDaCasaJson(String timeDaCasaJson) {
        this.timeDaCasaJson = timeDaCasaJson;
    }

    public String getTimeVisitanteJson() {
        return timeVisitanteJson;
    }

    public void setTimeVisitanteJson(String timeVisitanteJson) {
        this.timeVisitanteJson = timeVisitanteJson;
    }

    public OffsetDateTime getDataInicio() {
        return dataInicio;
    }

    public void setDataInicio(OffsetDateTime dataInicio) {
        this.dataInicio = dataInicio;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }
}


