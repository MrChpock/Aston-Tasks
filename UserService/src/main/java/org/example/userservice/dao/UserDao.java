package org.example.userservice.dao;

import org.example.userservice.entity.User;
import java.util.List;

public interface UserDao {

    void create(User user);

    User findById(Long id);

    List<User> findAll();

    void update(User user);

    boolean delete(Long id);
}
