package ro.agentie.api;

import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.data.rest.core.config.RepositoryRestConfiguration;
import org.springframework.data.rest.webmvc.config.RepositoryRestConfigurer;
import org.springframework.http.HttpMethod;
import org.springframework.web.servlet.config.annotation.CorsRegistry;

import ro.agentie.domain.shared.Zona;

@Configuration
@Profile("!memory")
public class ZoneExportConfiguration implements RepositoryRestConfigurer {
    @Override
    public void configureRepositoryRestConfiguration(
            RepositoryRestConfiguration config, CorsRegistry cors) {
        // The zone catalog is safe to browse. Workflow writes go through the application services.
        config.getExposureConfiguration()
                .forDomainType(Zona.class)
                .withCollectionExposure((metadata, methods) -> methods.disable(HttpMethod.POST))
                .withItemExposure(
                        (metadata, methods) ->
                                methods.disable(
                                        HttpMethod.PUT, HttpMethod.PATCH, HttpMethod.DELETE));
    }
}