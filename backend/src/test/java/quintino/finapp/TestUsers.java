package quintino.finapp;

import java.time.Instant;

import jakarta.persistence.EntityManager;
import quintino.finapp.user.entity.User;

/** Creates the owner that every record needs in the tests that use the database. */
public final class TestUsers {

    private TestUsers() {
    }

    public static Long create(EntityManager entityManager, String name) {
        User user = new User(name, name.toLowerCase() + "@example.com", "hash", Instant.parse("2026-01-01T12:00:00Z"));
        entityManager.persist(user);
        return user.getId();
    }

}
