package quintino.finapp.expense.type.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import quintino.finapp.expense.type.entity.ExpenseType;

import java.util.List;

public interface ExpenseTypeRepository extends JpaRepository<ExpenseType, Long> {

    List<ExpenseType> findAllByOrderByNameAsc();

    boolean existsByNameIgnoreCase(String name);

    boolean existsByNameIgnoreCaseAndIdNot(String name, Long id);

}
