package quintino.finapp.income.entry.repository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import quintino.finapp.income.entry.entity.Income;
import quintino.finapp.income.entry.service.MonthlyIncomeTotal;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

/** Every query filters by user. It does not inherit the ready-made queries of Spring Data, which have no such filter. */
public interface IncomeRepository extends Repository<Income, Long> {

    Income save(Income income);

    List<Income> saveAll(Iterable<Income> incomes);

    /** The income must come from {@link #findByIdAndUserId}. */
    void delete(Income income);

    Optional<Income> findByIdAndUserId(Long id, Long userId);

    /** Null filters are ignored. The casts tell PostgreSQL the type of a null date. */
    @Query("""
            select i
            from Income i
            where i.userId = :userId
              and (cast(:from as LocalDate) is null or i.entryDate >= :from)
              and (cast(:to as LocalDate) is null or i.entryDate <= :to)
              and (:incomeTypeId is null or i.incomeTypeId = :incomeTypeId)
            order by i.entryDate desc, i.id desc
            """)
    Page<Income> findAllByFilters(Long userId, LocalDate from, LocalDate to, Long incomeTypeId,
            Pageable pageable);

    /** Months without incomes are not returned. */
    @Query("""
            select new quintino.finapp.income.entry.service.MonthlyIncomeTotal(
                i.incomeTypeId, month(i.entryDate), sum(i.amount))
            from Income i
            where i.userId = :userId
              and i.entryDate between :from and :to
            group by i.incomeTypeId, month(i.entryDate)
            """)
    List<MonthlyIncomeTotal> sumByTypeAndMonth(Long userId, LocalDate from, LocalDate to);

    @Query("select distinct year(i.entryDate) from Income i where i.userId = :userId")
    List<Integer> findYears(Long userId);

}
