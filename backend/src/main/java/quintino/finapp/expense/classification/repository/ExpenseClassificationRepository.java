package quintino.finapp.expense.classification.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import quintino.finapp.expense.classification.entity.ExpenseClassification;

public interface ExpenseClassificationRepository extends JpaRepository<ExpenseClassification, Long> {

    List<ExpenseClassification> findAllByOrderByNameAsc();

    boolean existsByNameIgnoreCase(String name);

    boolean existsByNameIgnoreCaseAndIdNot(String name, Long id);

}
