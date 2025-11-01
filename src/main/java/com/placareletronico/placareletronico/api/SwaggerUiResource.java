package com.placareletronico.placareletronico.api;

import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;

@Path("/swagger-ui")
public class SwaggerUiResource {

    @GET
    @Produces(MediaType.TEXT_HTML)
    public String index() {
        return "<!DOCTYPE html>" +
                "<html><head><meta charset=\"UTF-8\"/>" +
                "<title>Swagger UI</title>" +
                "<link rel=\"stylesheet\" href=\"https://unpkg.com/swagger-ui-dist@5.17.14/swagger-ui.css\" />" +
                "</head><body>" +
                "<div id=\"swagger-ui\"></div>" +
                "<script src=\"https://unpkg.com/swagger-ui-dist@5.17.14/swagger-ui-bundle.js\"></script>" +
                "<script src=\"https://unpkg.com/swagger-ui-dist@5.17.14/swagger-ui-standalone-preset.js\"></script>" +
                // usar caminho relativo para funcionar em qualquer context-root (/placar, /, etc.) e habilitar Authorize
                "<script>window.ui = SwaggerUIBundle({" +
                "url: 'openapi'," +
                "dom_id: '#swagger-ui'," +
                "presets: [SwaggerUIBundle.presets.apis, SwaggerUIStandalonePreset]," +
                "layout: 'StandaloneLayout'," +
                "persistAuthorization: true" +
                "});</script>" +
                "</body></html>";
    }
}


