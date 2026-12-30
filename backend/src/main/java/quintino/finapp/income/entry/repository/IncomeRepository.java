package quintino.finapp.income.entry.repository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import quintino.finapp.income.entry.entity.Income;

import java.time.LocalDate;

public interface IncomeRepository extends JpaRepository<Income, Long> {

    /** Null filters are ignored. The casts tell PostgreSQL the type of a null date. */
    @Query("""
            select i
            from Income i
            where (cast(:from as LocalDate) is null or i.entryDate >= :from)
              and (cast(:to as LocalDate) is null or i.entryDate <= :to)
              and (:incomeTypeId is null or i.incomeTypeId = :incomeTypeId)
            order by i.entryDate desc, i.id desc
            """)
    Page<Income> findAllByFilters(LocalDate from, LocalDate to, Long incomeTypeId, Pageable pageable);

}
