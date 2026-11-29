package com.ventureseed.gateway;

import java.net.URI;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class UnifiedSwaggerController {
    private static final String SWAGGER_UI_HTML = """
            <!doctype html>
            <html lang="en">
            <head>
              <meta charset="utf-8">
              <meta name="viewport" content="width=device-width, initial-scale=1">
              <title>VentureSeed API Documentation</title>
              <link rel="stylesheet" href="/webjars/swagger-ui/5.32.2/swagger-ui.css">
              <link rel="icon" type="image/png" href="/webjars/swagger-ui/5.32.2/favicon-32x32.png">
              <style>html { box-sizing: border-box; overflow-y: scroll; } *, *:before, *:after { box-sizing: inherit; } body { margin: 0; background: #fafafa; }</style>
            </head>
            <body>
              <div id="swagger-ui"></div>
              <script src="/webjars/swagger-ui/5.32.2/swagger-ui-bundle.js"></script>
              <script src="/webjars/swagger-ui/5.32.2/swagger-ui-standalone-preset.js"></script>
              <script>
                window.onload = function () {
                  window.ui = SwaggerUIBundle({
                    urls: [
                      { name: "Auth and Users", url: "/auth/v3/api-docs" },
                      { name: "Campaigns", url: "/campaign/v3/api-docs" },
                      { name: "Contributions", url: "/contribution/v3/api-docs" },
                      { name: "Payments", url: "/payment/v3/api-docs" }
                    ],
                    "urls.primaryName": "Campaigns",
                    dom_id: "#swagger-ui",
                    deepLinking: true,
                    displayRequestDuration: true,
                    filter: true,
                    presets: [SwaggerUIBundle.presets.apis, SwaggerUIStandalonePreset],
                    layout: "StandaloneLayout"
                  });
                };
              </script>
            </body>
            </html>
            """;

    @GetMapping(value = {"/swagger-ui.html", "/swagger-ui"}, produces = MediaType.TEXT_HTML_VALUE)
    public String swaggerUi() {
        return SWAGGER_UI_HTML;
    }

    @GetMapping("/")
    public ResponseEntity<Void> root() {
        return ResponseEntity.status(HttpStatus.FOUND).location(URI.create("/swagger-ui.html")).build();
    }
}
