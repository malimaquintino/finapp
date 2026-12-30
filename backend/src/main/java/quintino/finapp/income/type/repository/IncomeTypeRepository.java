package quintino.finapp.income.type.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import quintino.finapp.income.type.entity.IncomeType;

import java.util.List;

public interface IncomeTypeRepository extends JpaRepository<IncomeType, Long> {

    List<IncomeType> findAllByOrderByNameAsc();

    boolean existsByNameIgnoreCase(String name);

    boolean existsByNameIgnoreCaseAndIdNot(String name, Long id);

}
