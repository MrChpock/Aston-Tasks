package org.example.userservice.dao;

import org.example.userservice.entity.User;
import org.example.userservice.utils.HibernateSessionFactoryUtil;
import org.hibernate.HibernateException;
import org.hibernate.Session;
import org.hibernate.SessionFactory;
import org.hibernate.Transaction;
import org.hibernate.exception.ConstraintViolationException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.List;

public class UserDaoImplement implements UserDao {

    private static final Logger log = LoggerFactory.getLogger(UserDaoImplement.class);
    private final SessionFactory sessionFactory;

    public UserDaoImplement() {
        this(HibernateSessionFactoryUtil.getSessionFactory());
    }

    public UserDaoImplement(SessionFactory sessionFactory) {
        this.sessionFactory = sessionFactory;
    }

    @Override
    public void create(User user) {
        Session session = null;
        Transaction transaction = null;
        try {
            session = sessionFactory.openSession();
            transaction = session.beginTransaction();
            session.persist(user);
            transaction.commit();
            log.info("Создан пользователь id={}", user.getId());
        } catch (ConstraintViolationException e) {
            rollback(transaction);
            log.error("Пользователь с таким email уже существует", e);
            throw new RuntimeException("Пользователь с таким email уже существует", e);
        } catch (HibernateException e) {
            rollback(transaction);
            log.error("Ошибка при создании пользователя", e);
            throw new RuntimeException("Ошибка при создании пользователя", e);
        } finally {
            close(session);
        }
    }

    @Override
    public User findById(Long id) {
        Session session = null;
        Transaction transaction = null;
        try {
            session = sessionFactory.openSession();
            transaction = session.beginTransaction();
            User user = session.find(User.class, id);
            transaction.commit();
            return user;
        } catch (HibernateException e) {
            rollback(transaction);
            log.error("Ошибка при поиске пользователя id={}", id, e);
            throw new RuntimeException("Ошибка при поиске пользователя", e);
        } finally {
            close(session);
        }
    }

    @Override
    public List<User> findAll() {
        Session session = null;
        Transaction transaction = null;
        try {
            session = sessionFactory.openSession();
            transaction = session.beginTransaction();
            List<User> users = session.createQuery("from User", User.class).list();
            transaction.commit();
            return users;
        } catch (HibernateException e) {
            rollback(transaction);
            log.error("Ошибка при получении списка пользователей", e);
            throw new RuntimeException("Ошибка при получении списка пользователей", e);
        } finally {
            close(session);
        }
    }

    @Override
    public void update(User user) {
        Session session = null;
        Transaction transaction = null;
        try {
            session = sessionFactory.openSession();
            transaction = session.beginTransaction();
            session.merge(user);
            transaction.commit();
            log.info("Обновлён пользователь id={}", user.getId());
        } catch (ConstraintViolationException e) {
            rollback(transaction);
            log.error("Пользователь с таким email уже существует", e);
            throw new RuntimeException("Пользователь с таким email уже существует", e);
        } catch (HibernateException e) {
            rollback(transaction);
            log.error("Ошибка при обновлении пользователя", e);
            throw new RuntimeException("Ошибка при обновлении пользователя", e);
        } finally {
            close(session);
        }
    }

    @Override
    public boolean delete(Long id) {
        Session session = null;
        Transaction transaction = null;
        try {
            session = sessionFactory.openSession();
            transaction = session.beginTransaction();
            User user = session.find(User.class, id);
            if (user == null) {
                transaction.commit();
                log.info("Функция удаления: пользователь id={} не найден", id);
                return false;
            }
            session.remove(user);
            transaction.commit();
            log.info("Удалён пользователь id={}", id);
            return true;
        } catch (HibernateException e) {
            rollback(transaction);
            log.error("Ошибка при удалении пользователя id={}", id, e);
            throw new RuntimeException("Ошибка при удалении пользователя", e);
        } finally {
            close(session);
        }
    }

    private void rollback(Transaction transaction) {
        if (transaction != null && transaction.isActive()) {
            transaction.rollback();
        }
    }

    private void close(Session session) {
        if (session != null && session.isOpen()) {
            session.close();
        }
    }
}