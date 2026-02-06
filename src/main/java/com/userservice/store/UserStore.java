package com.userservice.store;

import com.userservice.model.User;

import java.util.Optional;

public interface UserStore {

    void save(User user);
    Optional<User> findById(long id);

    void update(User user);

    void delete(long id);

    boolean exists(long id);
}