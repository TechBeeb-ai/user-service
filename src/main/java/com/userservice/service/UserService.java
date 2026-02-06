package com.userservice.service;

import com.userservice.exception.UserNotFoundException;
import com.userservice.model.User;
import com.userservice.store.UserStore;

public class UserService {

    private final UserStore userStore;

    public UserService(UserStore userStore) {
        if (userStore == null) {
            throw new IllegalArgumentException("UserStore cannot be null");
        }
        this.userStore = userStore;
    }

    public User createUser(long id, String name, String email) {
        if (userStore.exists(id)) {
            throw new IllegalArgumentException("User with id " + id + " already exists");
        }
        User user = new User(id, name, email);
        userStore.save(user);
        return user;
    }

    public User getUser(long id) throws UserNotFoundException {
        return userStore.findById(id)
                .orElseThrow(() -> new UserNotFoundException(id));
    }

    public User updateUserEmail(long id, String newEmail) throws UserNotFoundException {
        User existingUser = getUser(id);
        User updatedUser = existingUser.withEmail(newEmail);
        userStore.update(updatedUser);
        return updatedUser;
    }

    public void deleteUser(long id) throws UserNotFoundException {
        if (!userStore.exists(id)) {
            throw new UserNotFoundException(id);
        }
        userStore.delete(id);
    }
}