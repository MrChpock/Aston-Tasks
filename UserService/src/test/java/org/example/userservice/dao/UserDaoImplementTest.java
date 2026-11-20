package org.example.userservice.dao;

import org.example.userservice.entity.User;
import org.hibernate.Session;
import org.hibernate.SessionFactory;
import org.hibernate.Transaction;
import org.hibernate.cfg.Configuration;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;
import java.util.List;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@Testcontainers(disabledWithoutDocker = true)
class UserDaoImplementTest {

    @Container
    static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:18");

    private static SessionFactory sessionFactory;

    private UserDaoImplement userDao;

    @BeforeAll
    static void createSessionFactory() {
        Configuration configuration = new Configuration().configure();
        configuration.setProperty("hibernate.connection.url", postgres.getJdbcUrl());
        configuration.setProperty("hibernate.connection.username", postgres.getUsername());
        configuration.setProperty("hibernate.connection.password", postgres.getPassword());
        configuration.setProperty("hibernate.hbm2ddl.auto", "create");

        sessionFactory = configuration.buildSessionFactory();
    }

    @AfterAll
    static void closeSessionFactory() {
        if (sessionFactory != null) {
            sessionFactory.close();
        }
    }

    @BeforeEach
    void setUp() {
        userDao = new UserDaoImplement(sessionFactory);
        clearTable();
    }

    //create

    @Test
    void create_validUser_assignsIdAndSavesToDatabase() {
        User user = new User("Иван", "ivan@mail.com", 25);

        userDao.create(user);

        assertNotNull(user.getId());
        User fromDb = findInDatabase(user.getId());
        assertNotNull(fromDb);
        assertEquals("Иван", fromDb.getName());
        assertEquals("ivan@mail.com", fromDb.getEmail());
        assertEquals(25, fromDb.getAge());
    }

    @Test
    void create_validUser_fillsCreatedAt() {
        User user = new User("Иван", "ivan@mail.com", 25);

        userDao.create(user);

        User fromDb = findInDatabase(user.getId());
        assertNotNull(fromDb.getCreatedAt());
    }

    @Test
    void create_duplicateEmail_throwsException() {
        userDao.create(new User("Иван", "ivan@mail.com", 25));
        User duplicate = new User("Другой Иван", "ivan@mail.com", 30);

        RuntimeException error = assertThrows(RuntimeException.class,
                () -> userDao.create(duplicate));

        assertEquals("Пользователь с таким email уже существует", error.getMessage());
        assertEquals(1, countUsers());
    }

    @Test
    void create_afterDuplicateError_daoKeepsWorking() {
        userDao.create(new User("Иван", "ivan@mail.com", 25));
        assertThrows(RuntimeException.class,
                () -> userDao.create(new User("Дубль", "ivan@mail.com", 30)));

        userDao.create(new User("Пётр", "petr@mail.com", 30));

        assertEquals(2, userDao.findAll().size());
    }

    //findById

    @Test
    void findById_userExists_returnsUser() {
        User user = new User("Иван", "ivan@mail.com", 25);
        userDao.create(user);

        User found = userDao.findById(user.getId());

        assertNotNull(found);
        assertEquals("Иван", found.getName());
        assertEquals("ivan@mail.com", found.getEmail());
    }

    @Test
    void findById_userNotFound_returnsNull() {
        User found = userDao.findById(999L);

        assertNull(found);
    }

    //findAll

    @Test
    void findAll_emptyTable_returnsEmptyList() {
        List<User> users = userDao.findAll();

        assertTrue(users.isEmpty());
    }

    @Test
    void findAll_twoUsers_returnsBoth() {
        userDao.create(new User("Иван", "ivan@mail.com", 25));
        userDao.create(new User("Пётр", "petr@mail.com", 30));

        List<User> users = userDao.findAll();

        assertEquals(2, users.size());
    }

    //update

    @Test
    void update_changesDataInDatabase() {
        User user = new User("Иван", "ivan@mail.com", 25);
        userDao.create(user);

        user.setName("Пётр");
        user.setEmail("petr@mail.com");
        user.setAge(30);
        userDao.update(user);

        User fromDb = findInDatabase(user.getId());
        assertEquals("Пётр", fromDb.getName());
        assertEquals("petr@mail.com", fromDb.getEmail());
        assertEquals(30, fromDb.getAge());
    }

    @Test
    void update_emailOfAnotherUser_throwsExceptionAndKeepsOldData() {
        User first = new User("Иван", "ivan@mail.com", 25);
        User second = new User("Пётр", "petr@mail.com", 30);
        userDao.create(first);
        userDao.create(second);

        second.setEmail("ivan@mail.com");

        RuntimeException error = assertThrows(RuntimeException.class,
                () -> userDao.update(second));

        assertEquals("Пользователь с таким email уже существует", error.getMessage());
        User fromDb = findInDatabase(second.getId());
        assertEquals("petr@mail.com", fromDb.getEmail());
    }

    //delete

    @Test
    void delete_userExists_returnsTrueAndRemovesUser() {
        User user = new User("Иван", "ivan@mail.com", 25);
        userDao.create(user);

        boolean result = userDao.delete(user.getId());

        assertTrue(result);
        assertNull(findInDatabase(user.getId()));
    }

    @Test
    void delete_userNotFound_returnsFalse() {
        boolean result = userDao.delete(999L);

        assertFalse(result);
    }


    private void clearTable() {
        try (Session session = sessionFactory.openSession()) {
            Transaction transaction = session.beginTransaction();
            session.createNativeMutationQuery("truncate table users restart identity").executeUpdate();
            transaction.commit();
        }
    }

    private User findInDatabase(Long id) {
        try (Session session = sessionFactory.openSession()) {
            return session.find(User.class, id);
        }
    }

    private long countUsers() {
        try (Session session = sessionFactory.openSession()) {
            return session.createQuery("select count(u) from User u", Long.class).getSingleResult();
        }
    }
}