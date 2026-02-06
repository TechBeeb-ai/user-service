package com.userservice.verticle;

import com.userservice.exception.UserNotFoundException;
import com.userservice.model.User;
import com.userservice.service.UserService;
import com.userservice.store.InMemoryUserStore;
import io.vertx.core.AbstractVerticle;
import io.vertx.core.Promise;
import io.vertx.core.http.HttpServer;
import io.vertx.core.json.JsonObject;
import io.vertx.ext.web.Router;
import io.vertx.ext.web.RoutingContext;
import io.vertx.ext.web.handler.BodyHandler;


public class UserServiceVerticle extends AbstractVerticle {

    private UserService userService;
    private HttpServer server;

    @Override
    public void start(Promise<Void> startPromise) {
        userService = new UserService(new InMemoryUserStore());

        Router router = Router.router(vertx);
        router.route().handler(BodyHandler.create());

        router.post("/users").handler(this::createUser);
        router.get("/users/:id").handler(this::getUser);
        router.put("/users/:id/email").handler(this::updateUserEmail);
        router.delete("/users/:id").handler(this::deleteUser);

        int port = config().getInteger("http.port", 8080);
        server = vertx.createHttpServer()
                .requestHandler(router)
                .listen(port, result -> {
                    if (result.succeeded()) {
                        System.out.println("HTTP server started on port " + port);
                        startPromise.complete();
                    } else {
                        System.err.println("Failed to start HTTP server: " + result.cause().getMessage());
                        startPromise.fail(result.cause());
                    }
                });
    }

    @Override
    public void stop(Promise<Void> stopPromise) {
        if (server != null) {
            server.close(result -> {
                if (result.succeeded()) {
                    stopPromise.complete();
                } else {
                    stopPromise.fail(result.cause());
                }
            });
        } else {
            stopPromise.complete();
        }
    }


    private void createUser(RoutingContext ctx) {
        try {
            JsonObject body = ctx.body().asJsonObject();

            if (body == null) {
                ctx.response()
                        .setStatusCode(400)
                        .end(new JsonObject().put("error", "Request body is required").encode());
                return;
            }

            Long id = body.getLong("id");
            String name = body.getString("name");
            String email = body.getString("email");

            if (id == null || name == null || email == null) {
                ctx.response()
                        .setStatusCode(400)
                        .end(new JsonObject().put("error", "id, name, and email are required").encode());
                return;
            }

            User user = userService.createUser(id, name, email);

            ctx.response()
                    .setStatusCode(201)
                    .putHeader("Content-Type", "application/json")
                    .end(userToJson(user).encode());

        } catch (IllegalArgumentException e) {
            ctx.response()
                    .setStatusCode(400)
                    .end(new JsonObject().put("error", e.getMessage()).encode());
        } catch (Exception e) {
            ctx.response()
                    .setStatusCode(500)
                    .end(new JsonObject().put("error", "Internal server error").encode());
        }
    }


    private void getUser(RoutingContext ctx) {
        try {
            String idParam = ctx.pathParam("id");
            long id = Long.parseLong(idParam);

            User user = userService.getUser(id);

            ctx.response()
                    .setStatusCode(200)
                    .putHeader("Content-Type", "application/json")
                    .end(userToJson(user).encode());

        } catch (NumberFormatException e) {
            ctx.response()
                    .setStatusCode(400)
                    .end(new JsonObject().put("error", "Invalid user id format").encode());
        } catch (UserNotFoundException e) {
            ctx.response()
                    .setStatusCode(404)
                    .end(new JsonObject().put("error", e.getMessage()).encode());
        } catch (Exception e) {
            ctx.response()
                    .setStatusCode(500)
                    .end(new JsonObject().put("error", "Internal server error").encode());
        }
    }

    private void updateUserEmail(RoutingContext ctx) {
        try {
            String idParam = ctx.pathParam("id");
            long id = Long.parseLong(idParam);

            JsonObject body = ctx.body().asJsonObject();

            if (body == null) {
                ctx.response()
                        .setStatusCode(400)
                        .end(new JsonObject().put("error", "Request body is required").encode());
                return;
            }

            String email = body.getString("email");

            if (email == null || email.trim().isEmpty()) {
                ctx.response()
                        .setStatusCode(400)
                        .end(new JsonObject().put("error", "email is required").encode());
                return;
            }

            User user = userService.updateUserEmail(id, email);

            ctx.response()
                    .setStatusCode(200)
                    .putHeader("Content-Type", "application/json")
                    .end(userToJson(user).encode());

        } catch (NumberFormatException e) {
            ctx.response()
                    .setStatusCode(400)
                    .end(new JsonObject().put("error", "Invalid user id format").encode());
        } catch (UserNotFoundException e) {
            ctx.response()
                    .setStatusCode(404)
                    .end(new JsonObject().put("error", e.getMessage()).encode());
        } catch (IllegalArgumentException e) {
            ctx.response()
                    .setStatusCode(400)
                    .end(new JsonObject().put("error", e.getMessage()).encode());
        } catch (Exception e) {
            ctx.response()
                    .setStatusCode(500)
                    .end(new JsonObject().put("error", "Internal server error").encode());
        }
    }


    private void deleteUser(RoutingContext ctx) {
        try {
            String idParam = ctx.pathParam("id");
            long id = Long.parseLong(idParam);

            userService.deleteUser(id);

            ctx.response()
                    .setStatusCode(204)
                    .end();

        } catch (NumberFormatException e) {
            ctx.response()
                    .setStatusCode(400)
                    .end(new JsonObject().put("error", "Invalid user id format").encode());
        } catch (UserNotFoundException e) {
            ctx.response()
                    .setStatusCode(404)
                    .end(new JsonObject().put("error", e.getMessage()).encode());
        } catch (Exception e) {
            ctx.response()
                    .setStatusCode(500)
                    .end(new JsonObject().put("error", "Internal server error").encode());
        }
    }

    private JsonObject userToJson(User user) {
        return new JsonObject()
                .put("id", user.getId())
                .put("name", user.getName())
                .put("email", user.getEmail());
    }
}