package com.petstore.user;

import com.petstore.user.model.User;
import io.javalin.http.BadRequestResponse;
import io.javalin.http.NotFoundResponse;

import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

public class UserService {

    private final UserRepository repo;

    public UserService(UserRepository repo) {
        this.repo = repo;
    }

    public void createUser(User user) {
        if (user.getId() == null) {
            user.setId(ThreadLocalRandom.current().nextLong(1, Long.MAX_VALUE));
        }
        repo.insert(user);
    }

    public void createUsersWithList(List<User> users) {
        users.forEach(u -> {
            if (u.getId() == null) {
                u.setId(ThreadLocalRandom.current().nextLong(1, Long.MAX_VALUE));
            }
        });
        users.forEach(repo::insert);
    }

    public String login(String username, String password) {
        var user = repo.findByUsername(username);
        if (user == null || !password.equals(user.getPassword())) {
            throw new BadRequestResponse("Invalid username/password supplied");
        }
        return "logged-in-user-session-" + username;
    }

    public User getUserByUsername(String username) {
        var user = repo.findByUsername(username);
        if (user == null) throw new NotFoundResponse("User not found");
        return user;
    }

    public void updateUser(String username, User user) {
        if (!repo.updateByUsername(username, user)) {
            throw new NotFoundResponse("User not found");
        }
    }

    public void deleteUser(String username) {
        if (!repo.deleteByUsername(username)) {
            throw new NotFoundResponse("User not found");
        }
    }
}
