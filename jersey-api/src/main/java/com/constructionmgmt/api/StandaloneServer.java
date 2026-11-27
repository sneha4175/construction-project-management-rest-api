package com.constructionmgmt.api;

import org.glassfish.grizzly.http.server.HttpServer;
import org.glassfish.jersey.grizzly2.httpserver.GrizzlyHttpServerFactory;

import java.net.URI;

/** Local development server (no WebLogic needed):  mvn -pl jersey-api exec:java */
public class StandaloneServer {
    public static void main(String[] args) throws Exception {
        URI base = URI.create(System.getProperty("api.baseUri", "http://localhost:8080/api/v1/"));
        HttpServer server = GrizzlyHttpServerFactory.createHttpServer(base, new ConstructionApplication());
        Runtime.getRuntime().addShutdownHook(new Thread(server::shutdownNow));
        System.out.println("Jersey API running at " + base + "  (Ctrl+C to stop)");
        Thread.currentThread().join();
    }
}
