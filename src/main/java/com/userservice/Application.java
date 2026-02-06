package com.userservice;

import com.userservice.verticle.UserServiceVerticle;
import io.vertx.core.Vertx;

public class Application {

    public static void main(String[] args) {
        Vertx vertx = Vertx.vertx();
        vertx.deployVerticle(new UserServiceVerticle(), result -> {
            if (result.succeeded()) {
                System.out.println("UserServiceVerticle deployed successfully");
            } else {
                System.err.println("Failed to deploy UserServiceVerticle: " + result.cause().getMessage());
                vertx.close();
            }
        });
    }
}