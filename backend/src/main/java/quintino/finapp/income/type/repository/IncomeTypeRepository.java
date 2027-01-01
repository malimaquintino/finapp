package quintino.finapp.income.type.repository;

import org.springframework.data.repository.Repository;
import quintino.finapp.income.type.entity.IncomeType;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

/** Every query filters by user. It does not inherit the ready-made queries of Spring Data, which have no such filter. */
public interface IncomeTypeRepository extends Repository<IncomeType, Long> {

    IncomeType save(IncomeType type);

    Optional<IncomeType> findByIdAndUserId(Long id, Long userId);

    boolean existsByIdAndUserId(Long id, Long userId);

    List<IncomeType> findAllByUserIdAndIdIn(Long userId, Collection<Long> ids);

    List<IncomeType> findAllByUserIdOrderByNameAsc(Long userId);

    boolean existsByUserIdAndNameIgnoreCase(Long userId, String name);

    boolean existsByUserIdAndNameIgnoreCaseAndIdNot(Long userId, String name, Long id);

}
