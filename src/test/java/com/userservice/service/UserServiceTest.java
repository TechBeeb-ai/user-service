package com.userservice.service;

import com.userservice.exception.UserNotFoundException;
import com.userservice.model.User;
import com.userservice.store.InMemoryUserStore;
import com.userservice.store.UserStore;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

class UserServiceTest {

    private UserService userService;
    private UserStore userStore;

    @BeforeEach
    void setUp() {
        userStore = new InMemoryUserStore();
        userService = new UserService(userStore);
    }

    @Test
    @DisplayName("Should create user successfully")
    void testCreateUser() {
        User user = userService.createUser(1L, "John Doe", "john@example.com");

        assertNotNull(user);
        assertEquals(1L, user.getId());
        assertEquals("John Doe", user.getName());
        assertEquals("john@example.com", user.getEmail());
    }

    @Test
    @DisplayName("Should throw exception when creating user with duplicate id")
    void testCreateUserWithDuplicateId() {
        userService.createUser(1L, "John Doe", "john@example.com");

        assertThrows(IllegalArgumentException.class, () -> {
            userService.createUser(1L, "Jane Doe", "jane@example.com");
        });
    }

    @Test
    @DisplayName("Should throw exception when creating user with null name")
    void testCreateUserWithNullName() {
        assertThrows(IllegalArgumentException.class, () -> {
            userService.createUser(1L, null, "john@example.com");
        });
    }

    @Test
    @DisplayName("Should throw exception when creating user with empty name")
    void testCreateUserWithEmptyName() {
        assertThrows(IllegalArgumentException.class, () -> {
            userService.createUser(1L, "", "john@example.com");
        });
    }

    @Test
    @DisplayName("Should throw exception when creating user with null email")
    void testCreateUserWithNullEmail() {
        assertThrows(IllegalArgumentException.class, () -> {
            userService.createUser(1L, "John Doe", null);
        });
    }

    @Test
    @DisplayName("Should get user by id successfully")
    void testGetUser() throws UserNotFoundException {
        userService.createUser(1L, "John Doe", "john@example.com");

        User user = userService.getUser(1L);

        assertNotNull(user);
        assertEquals(1L, user.getId());
        assertEquals("John Doe", user.getName());
        assertEquals("john@example.com", user.getEmail());
    }

    @Test
    @DisplayName("Should throw UserNotFoundException when user doesn't exist")
    void testGetUserNotFound() {
        UserNotFoundException exception = assertThrows(UserNotFoundException.class, () -> {
            userService.getUser(999L);
        });

        assertEquals(999L, exception.getUserId());
        assertTrue(exception.getMessage().contains("999"));
    }

    @Test
    @DisplayName("Should update user email successfully")
    void testUpdateUserEmail() throws UserNotFoundException {
        userService.createUser(1L, "John Doe", "john@example.com");

        User updatedUser = userService.updateUserEmail(1L, "newemail@example.com");

        assertNotNull(updatedUser);
        assertEquals(1L, updatedUser.getId());
        assertEquals("John Doe", updatedUser.getName());
        assertEquals("newemail@example.com", updatedUser.getEmail());

        // Verify the change persisted
        User retrievedUser = userService.getUser(1L);
        assertEquals("newemail@example.com", retrievedUser.getEmail());
    }

    @Test
    @DisplayName("Should throw UserNotFoundException when updating non-existent user")
    void testUpdateUserEmailNotFound() {
        assertThrows(UserNotFoundException.class, () -> {
            userService.updateUserEmail(999L, "newemail@example.com");
        });
    }

    @Test
    @DisplayName("Should throw exception when updating email to null")
    void testUpdateUserEmailToNull() {
        userService.createUser(1L, "John Doe", "john@example.com");

        assertThrows(IllegalArgumentException.class, () -> {
            userService.updateUserEmail(1L, null);
        });
    }

    @Test
    @DisplayName("Should delete user successfully")
    void testDeleteUser() throws UserNotFoundException {
        userService.createUser(1L, "John Doe", "john@example.com");

        userService.deleteUser(1L);

        assertThrows(UserNotFoundException.class, () -> {
            userService.getUser(1L);
        });
    }

    @Test
    @DisplayName("Should throw UserNotFoundException when deleting non-existent user")
    void testDeleteUserNotFound() {
        assertThrows(UserNotFoundException.class, () -> {
            userService.deleteUser(999L);
        });
    }

    @Test
    @DisplayName("Should throw exception when UserStore is null")
    void testConstructorWithNullStore() {
        assertThrows(IllegalArgumentException.class, () -> {
            new UserService(null);
        });
    }

    @Test
    @DisplayName("Should handle concurrent user creation")
    void testConcurrentUserCreation() throws InterruptedException {
        int threadCount = 10;
        ExecutorService executorService = Executors.newFixedThreadPool(threadCount);
        CountDownLatch latch = new CountDownLatch(threadCount);
        AtomicInteger successCount = new AtomicInteger(0);

        for (int i = 0; i < threadCount; i++) {
            final long userId = i;
            executorService.submit(() -> {
                try {
                    userService.createUser(userId, "User" + userId, "user" + userId + "@example.com");
                    successCount.incrementAndGet();
                } catch (Exception e) {
                    // Expected for duplicate attempts
                } finally {
                    latch.countDown();
                }
            });
        }

        latch.await();
        executorService.shutdown();

        assertEquals(threadCount, successCount.get());
    }

    @Test
    @DisplayName("Should handle concurrent read and write operations")
    void testConcurrentReadWrite() throws InterruptedException {
        userService.createUser(1L, "John Doe", "john@example.com");

        int threadCount = 20;
        ExecutorService executorService = Executors.newFixedThreadPool(threadCount);
        CountDownLatch latch = new CountDownLatch(threadCount);
        AtomicInteger successCount = new AtomicInteger(0);

        for (int i = 0; i < threadCount; i++) {
            final int index = i;
            executorService.submit(() -> {
                try {
                    if (index % 2 == 0) {
                        // Read operation
                        User user = userService.getUser(1L);
                        assertNotNull(user);
                    } else {
                        // Write operation
                        userService.updateUserEmail(1L, "email" + index + "@example.com");
                    }
                    successCount.incrementAndGet();
                } catch (Exception e) {
                    // Should not happen
                    e.printStackTrace();
                } finally {
                    latch.countDown();
                }
            });
        }

        latch.await();
        executorService.shutdown();

        assertEquals(threadCount, successCount.get());
    }
}