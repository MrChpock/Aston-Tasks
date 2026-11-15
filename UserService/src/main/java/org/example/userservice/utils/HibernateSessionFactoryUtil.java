package org.example.userservice.utils;

import org.hibernate.HibernateException;
import org.hibernate.SessionFactory;
import org.hibernate.cfg.Configuration;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class HibernateSessionFactoryUtil {

    private static final Logger log = LoggerFactory.getLogger(HibernateSessionFactoryUtil.class);

    private static SessionFactory sessionFactory;

    private HibernateSessionFactoryUtil() {
    }

    public static SessionFactory getSessionFactory() {
        if (sessionFactory == null) {
            try {
                sessionFactory = new Configuration().configure().buildSessionFactory();
                log.info("SessionFactory успешно создан");
            } catch (HibernateException e) {
                log.error("Не удалось создать SessionFactory", e);
                throw new RuntimeException("Не удалось подключиться к БД", e);
            }
        }
        return sessionFactory;
    }

    public static void shutdown() {
        if (sessionFactory != null && sessionFactory.isOpen()) {
            sessionFactory.close();
            log.info("SessionFactory закрыт");
        }
        sessionFactory = null;
    }
}