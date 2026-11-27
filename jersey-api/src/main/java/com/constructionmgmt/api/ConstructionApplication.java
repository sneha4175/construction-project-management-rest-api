package com.constructionmgmt.api;

import org.glassfish.jersey.jackson.JacksonFeature;
import org.glassfish.jersey.server.ResourceConfig;

import javax.ws.rs.ApplicationPath;

/** Jersey entry point. Base path: /api/v1 */
@ApplicationPath("/api/v1")
public class ConstructionApplication extends ResourceConfig {
    public ConstructionApplication() {
        packages("com.constructionmgmt.api.resource");
        register(JacksonFeature.class);
    }
}
