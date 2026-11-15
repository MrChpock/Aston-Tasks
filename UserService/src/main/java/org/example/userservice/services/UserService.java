package org.example.userservice.services;

import org.example.userservice.dao.UserDao;
import org.example.userservice.entity.User;

import java.util.List;

public class UserService {

    private static final String EMAIL_REGEX = "^[a-zA-Z0-9._%+-]+@[a-zA-Z0-9.-]+\\.[a-zA-Z]{2,}$";
    private static final int MAX_AGE = 120;

    private final UserDao userDao;

    public UserService(UserDao userDao) {
        this.userDao = userDao;
    }

    public User createUser(String name, String email, int age) {
        validate(name, email, age);
        User user = new User(name.trim(), email.trim().toLowerCase(), age);
        userDao.create(user);
        return user;
    }

    public User getUserById(Long id) {
        return userDao.findById(id);
    }

    public List<User> getAllUsers() {
        return userDao.findAll();
    }

    public boolean updateUser(Long id, String name, String email, int age) {
        validate(name, email, age);
        User user = userDao.findById(id);
        if (user == null) {
            return false;
        }
        user.setName(name.trim());
        user.setEmail(email.trim().toLowerCase());
        user.setAge(age);
        userDao.update(user);
        return true;
    }

    public boolean deleteUser(Long id) {
        return userDao.delete(id);
    }

    private void validate(String name, String email, int age) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Имя не может быть пустым");
        }
        if (email == null || !email.trim().matches(EMAIL_REGEX)) {
            throw new IllegalArgumentException("Некорректный email");
        }
        if (age < 0 || age > MAX_AGE) {
            throw new IllegalArgumentException("Возраст должен быть от 0 до " + MAX_AGE);
        }
    }
}