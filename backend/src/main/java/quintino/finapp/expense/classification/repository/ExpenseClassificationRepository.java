package quintino.finapp.expense.classification.repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

import org.springframework.data.repository.Repository;
import quintino.finapp.expense.classification.entity.ExpenseClassification;

/** Every query filters by user. It does not inherit the ready-made queries of Spring Data, which have no such filter. */
public interface ExpenseClassificationRepository extends Repository<ExpenseClassification, Long> {

    ExpenseClassification save(ExpenseClassification classification);

    Optional<ExpenseClassification> findByIdAndUserId(Long id, Long userId);

    boolean existsByIdAndUserId(Long id, Long userId);

    List<ExpenseClassification> findAllByUserIdAndIdIn(Long userId, Collection<Long> ids);

    List<ExpenseClassification> findAllByUserIdOrderByNameAsc(Long userId);

    boolean existsByUserIdAndNameIgnoreCase(Long userId, String name);

    boolean existsByUserIdAndNameIgnoreCaseAndIdNot(Long userId, String name, Long id);

}
