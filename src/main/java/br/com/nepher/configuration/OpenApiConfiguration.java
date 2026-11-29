package br.com.nepher.configuration;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.OAuthFlow;
import io.swagger.v3.oas.models.security.OAuthFlows;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Documento OpenAPI com o esquema OAuth2 Authorization Code (PKCE) do Keycloak, para que o Swagger UI
 * de desenvolvimento obtenha tokens sem fluxo de senha. Em produção o springdoc fica desligado
 * ({@code springdoc.api-docs.enabled=false}).
 */
@Configuration(proxyBeanMethods = false)
class OpenApiConfiguration {

    private static final String SCHEME = "keycloak";

    @Bean
    OpenAPI nepherOpenApi(@Value("${nepher.security.issuer-uri}") String issuerUri,
            @Value("${nepher.openapi.version:v1}") String version) {
        String oidcBase = issuerUri + "/protocol/openid-connect";
        OAuthFlow authorizationCode = new OAuthFlow()
                .authorizationUrl(oidcBase + "/auth")
                .tokenUrl(oidcBase + "/token");

        return new OpenAPI()
                .info(new Info()
                        .title("NEPHER API")
                        .version(version)
                        .description("API do marketplace de agendamento e SaaS de gestão NEPHER."))
                .components(new Components().addSecuritySchemes(SCHEME, new SecurityScheme()
                        .type(SecurityScheme.Type.OAUTH2)
                        .flows(new OAuthFlows().authorizationCode(authorizationCode))))
                .addSecurityItem(new SecurityRequirement().addList(SCHEME));
    }
}
