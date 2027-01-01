package quintino.finapp.user.repository;

import java.util.Optional;

import org.springframework.data.repository.Repository;
import quintino.finapp.user.entity.User;

/** Emails are stored in lower case, so the callers must search for them in lower case too. */
public interface UserRepository extends Repository<User, Long> {

    User save(User user);

    Optional<User> findById(Long id);

    Optional<User> findByEmail(String email);

    boolean existsByEmail(String email);

}
