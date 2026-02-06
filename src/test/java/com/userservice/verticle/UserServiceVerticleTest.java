package com.userservice.verticle;

import io.vertx.core.Vertx;
import io.vertx.core.json.JsonObject;
import io.vertx.ext.web.client.WebClient;
import io.vertx.ext.web.codec.BodyCodec;
import io.vertx.junit5.VertxExtension;
import io.vertx.junit5.VertxTestContext;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.extension.ExtendWith;

import static org.junit.jupiter.api.Assertions.*;

@ExtendWith(VertxExtension.class)
class UserServiceVerticleTest {

    private WebClient webClient;
    private int port = 8081;

    @BeforeEach
    void setUp(Vertx vertx, VertxTestContext testContext) {
        webClient = WebClient.create(vertx);

        JsonObject config = new JsonObject().put("http.port", port);

        vertx.deployVerticle(new UserServiceVerticle(),
                new io.vertx.core.DeploymentOptions().setConfig(config),
                testContext.succeedingThenComplete());
    }

    @AfterEach
    void tearDown(Vertx vertx, VertxTestContext testContext) {
        vertx.close(testContext.succeedingThenComplete());
    }

    @Test
    @DisplayName("Should create user via POST /users")
    void testCreateUser(Vertx vertx, VertxTestContext testContext) {
        JsonObject userJson = new JsonObject()
                .put("id", 1)
                .put("name", "John Doe")
                .put("email", "john@example.com");

        webClient.post(port, "localhost", "/users")
                .as(BodyCodec.jsonObject())
                .sendJsonObject(userJson, testContext.succeeding(response -> testContext.verify(() -> {
                    assertEquals(201, response.statusCode());
                    JsonObject body = response.body();
                    assertEquals(1, body.getLong("id"));
                    assertEquals("John Doe", body.getString("name"));
                    assertEquals("john@example.com", body.getString("email"));
                    testContext.completeNow();
                })));
    }

    @Test
    @DisplayName("Should return 400 for missing fields when creating user")
    void testCreateUserMissingFields(Vertx vertx, VertxTestContext testContext) {
        JsonObject userJson = new JsonObject()
                .put("id", 1)
                .put("name", "John Doe");

        webClient.post(port, "localhost", "/users")
                .as(BodyCodec.jsonObject())
                .sendJsonObject(userJson, testContext.succeeding(response -> testContext.verify(() -> {
                    assertEquals(400, response.statusCode());
                    assertTrue(response.body().containsKey("error"));
                    testContext.completeNow();
                })));
    }

    @Test
    @DisplayName("Should return 400 for duplicate user id")
    void testCreateDuplicateUser(Vertx vertx, VertxTestContext testContext) {
        JsonObject userJson = new JsonObject()
                .put("id", 1)
                .put("name", "John Doe")
                .put("email", "john@example.com");

        webClient.post(port, "localhost", "/users")
                .as(BodyCodec.jsonObject())
                .sendJsonObject(userJson, testContext.succeeding(response1 -> {
                    assertEquals(201, response1.statusCode());

                    // Try to create again with same id
                    webClient.post(port, "localhost", "/users")
                            .as(BodyCodec.jsonObject())
                            .sendJsonObject(userJson, testContext.succeeding(response2 -> testContext.verify(() -> {
                                assertEquals(400, response2.statusCode());
                                assertTrue(response2.body().containsKey("error"));
                                testContext.completeNow();
                            })));
                }));
    }

    @Test
    @DisplayName("Should get user via GET /users/:id")
    void testGetUser(Vertx vertx, VertxTestContext testContext) {
        JsonObject userJson = new JsonObject()
                .put("id", 1)
                .put("name", "John Doe")
                .put("email", "john@example.com");

        webClient.post(port, "localhost", "/users")
                .as(BodyCodec.jsonObject())
                .sendJsonObject(userJson, testContext.succeeding(response1 -> {
                    assertEquals(201, response1.statusCode());

                    webClient.get(port, "localhost", "/users/1")
                            .as(BodyCodec.jsonObject())
                            .send(testContext.succeeding(response2 -> testContext.verify(() -> {
                                assertEquals(200, response2.statusCode());
                                JsonObject body = response2.body();
                                assertEquals(1, body.getLong("id"));
                                assertEquals("John Doe", body.getString("name"));
                                assertEquals("john@example.com", body.getString("email"));
                                testContext.completeNow();
                            })));
                }));
    }

    @Test
    @DisplayName("Should return 404 when getting non-existent user")
    void testGetUserNotFound(Vertx vertx, VertxTestContext testContext) {
        webClient.get(port, "localhost", "/users/999")
                .as(BodyCodec.jsonObject())
                .send(testContext.succeeding(response -> testContext.verify(() -> {
                    assertEquals(404, response.statusCode());
                    assertTrue(response.body().containsKey("error"));
                    testContext.completeNow();
                })));
    }

    @Test
    @DisplayName("Should return 400 for invalid user id format")
    void testGetUserInvalidIdFormat(Vertx vertx, VertxTestContext testContext) {
        webClient.get(port, "localhost", "/users/invalid")
                .as(BodyCodec.jsonObject())
                .send(testContext.succeeding(response -> testContext.verify(() -> {
                    assertEquals(400, response.statusCode());
                    assertTrue(response.body().containsKey("error"));
                    testContext.completeNow();
                })));
    }

    @Test
    @DisplayName("Should update user email via PUT /users/:id/email")
    void testUpdateUserEmail(Vertx vertx, VertxTestContext testContext) {
        JsonObject userJson = new JsonObject()
                .put("id", 1)
                .put("name", "John Doe")
                .put("email", "john@example.com");

        webClient.post(port, "localhost", "/users")
                .as(BodyCodec.jsonObject())
                .sendJsonObject(userJson, testContext.succeeding(response1 -> {
                    assertEquals(201, response1.statusCode());

                    JsonObject emailUpdate = new JsonObject()
                            .put("email", "newemail@example.com");

                    webClient.put(port, "localhost", "/users/1/email")
                            .as(BodyCodec.jsonObject())
                            .sendJsonObject(emailUpdate, testContext.succeeding(response2 -> testContext.verify(() -> {
                                assertEquals(200, response2.statusCode());
                                JsonObject body = response2.body();
                                assertEquals("newemail@example.com", body.getString("email"));
                                testContext.completeNow();
                            })));
                }));
    }

    @Test
    @DisplayName("Should return 404 when updating non-existent user email")
    void testUpdateUserEmailNotFound(Vertx vertx, VertxTestContext testContext) {
        JsonObject emailUpdate = new JsonObject()
                .put("email", "newemail@example.com");

        webClient.put(port, "localhost", "/users/999/email")
                .as(BodyCodec.jsonObject())
                .sendJsonObject(emailUpdate, testContext.succeeding(response -> testContext.verify(() -> {
                    assertEquals(404, response.statusCode());
                    assertTrue(response.body().containsKey("error"));
                    testContext.completeNow();
                })));
    }

    @Test
    @DisplayName("Should delete user via DELETE /users/:id")
    void testDeleteUser(Vertx vertx, VertxTestContext testContext) {
        JsonObject userJson = new JsonObject()
                .put("id", 1)
                .put("name", "John Doe")
                .put("email", "john@example.com");

        webClient.post(port, "localhost", "/users")
                .as(BodyCodec.jsonObject())
                .sendJsonObject(userJson, testContext.succeeding(response1 -> {
                    assertEquals(201, response1.statusCode());

                    webClient.delete(port, "localhost", "/users/1")
                            .send(testContext.succeeding(response2 -> testContext.verify(() -> {
                                assertEquals(204, response2.statusCode());

                                // Verify user is deleted
                                webClient.get(port, "localhost", "/users/1")
                                        .as(BodyCodec.jsonObject())
                                        .send(testContext.succeeding(response3 -> testContext.verify(() -> {
                                            assertEquals(404, response3.statusCode());
                                            testContext.completeNow();
                                        })));
                            })));
                }));
    }

    @Test
    @DisplayName("Should return 404 when deleting non-existent user")
    void testDeleteUserNotFound(Vertx vertx, VertxTestContext testContext) {
        webClient.delete(port, "localhost", "/users/999")
                .as(BodyCodec.jsonObject())
                .send(testContext.succeeding(response -> testContext.verify(() -> {
                    assertEquals(404, response.statusCode());
                    assertTrue(response.body().containsKey("error"));
                    testContext.completeNow();
                })));
    }
}