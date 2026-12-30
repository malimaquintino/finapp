package quintino.finapp.expense.entry.repository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import quintino.finapp.expense.entry.entity.Expense;

import java.time.LocalDate;

public interface ExpenseRepository extends JpaRepository<Expense, Long> {

    /** Null filters are ignored. The casts tell PostgreSQL the type of a null date. */
    @Query("""
            select e
            from Expense e
            where (cast(:from as LocalDate) is null or e.entryDate >= :from)
              and (cast(:to as LocalDate) is null or e.entryDate <= :to)
              and (:expenseTypeId is null or e.expenseTypeId = :expenseTypeId)
            order by e.entryDate desc, e.id desc
            """)
    Page<Expense> findAllByFilters(LocalDate from, LocalDate to, Long expenseTypeId, Pageable pageable);

}
