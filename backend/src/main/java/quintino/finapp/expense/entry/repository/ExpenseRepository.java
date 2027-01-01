package quintino.finapp.expense.entry.repository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import quintino.finapp.expense.entry.entity.Expense;
import quintino.finapp.expense.entry.service.MonthlyExpenseTotal;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

/** Every query filters by user. It does not inherit the ready-made queries of Spring Data, which have no such filter. */
public interface ExpenseRepository extends Repository<Expense, Long> {

    Expense save(Expense expense);

    List<Expense> saveAll(Iterable<Expense> expenses);

    /** The expense must come from {@link #findByIdAndUserId}. */
    void delete(Expense expense);

    Optional<Expense> findByIdAndUserId(Long id, Long userId);

    /** Null filters are ignored. The casts tell PostgreSQL the type of a null date. */
    @Query("""
            select e
            from Expense e
            where e.userId = :userId
              and (cast(:from as LocalDate) is null or e.entryDate >= :from)
              and (cast(:to as LocalDate) is null or e.entryDate <= :to)
              and (:expenseTypeId is null or e.expenseTypeId = :expenseTypeId)
            order by e.entryDate desc, e.id desc
            """)
    Page<Expense> findAllByFilters(Long userId, LocalDate from, LocalDate to, Long expenseTypeId,
            Pageable pageable);

    /** Months without expenses are not returned. */
    @Query("""
            select new quintino.finapp.expense.entry.service.MonthlyExpenseTotal(
                e.expenseTypeId, month(e.entryDate), sum(e.amount))
            from Expense e
            where e.userId = :userId
              and e.entryDate between :from and :to
            group by e.expenseTypeId, month(e.entryDate)
            """)
    List<MonthlyExpenseTotal> sumByTypeAndMonth(Long userId, LocalDate from, LocalDate to);

    @Query("select distinct year(e.entryDate) from Expense e where e.userId = :userId")
    List<Integer> findYears(Long userId);

}
