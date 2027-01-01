package quintino.finapp.expense.type.repository;

import org.springframework.data.repository.Repository;
import quintino.finapp.expense.type.entity.ExpenseType;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

/** Every query filters by user. It does not inherit the ready-made queries of Spring Data, which have no such filter. */
public interface ExpenseTypeRepository extends Repository<ExpenseType, Long> {

    ExpenseType save(ExpenseType type);

    Optional<ExpenseType> findByIdAndUserId(Long id, Long userId);

    boolean existsByIdAndUserId(Long id, Long userId);

    List<ExpenseType> findAllByUserIdAndIdIn(Long userId, Collection<Long> ids);

    List<ExpenseType> findAllByUserIdOrderByNameAsc(Long userId);

    boolean existsByUserIdAndNameIgnoreCase(Long userId, String name);

    boolean existsByUserIdAndNameIgnoreCaseAndIdNot(Long userId, String name, Long id);

}
