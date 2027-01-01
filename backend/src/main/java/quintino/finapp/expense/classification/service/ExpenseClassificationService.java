package quintino.finapp.expense.classification.service;

import java.time.Clock;
import java.util.Collection;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import quintino.finapp.expense.classification.entity.ExpenseClassification;
import quintino.finapp.expense.classification.repository.ExpenseClassificationRepository;
import quintino.finapp.shared.error.ConflictException;
import quintino.finapp.shared.error.ResourceNotFoundException;

@Service
public class ExpenseClassificationService {

    private final ExpenseClassificationRepository repository;
    private final Clock clock;

    ExpenseClassificationService(ExpenseClassificationRepository repository, Clock clock) {
        this.repository = repository;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public List<ExpenseClassification> findAll(Long userId) {
        return repository.findAllByUserIdOrderByNameAsc(userId);
    }

    @Transactional(readOnly = true)
    public List<ExpenseClassification> findAllByIds(Long userId, Collection<Long> ids) {
        return repository.findAllByUserIdAndIdIn(userId, ids);
    }

    @Transactional(readOnly = true)
    public boolean existsById(Long userId, Long id) {
        return repository.existsByIdAndUserId(id, userId);
    }

    @Transactional
    public ExpenseClassification create(Long userId, String name) {
        String strippedName = name.strip();
        if (repository.existsByUserIdAndNameIgnoreCase(userId, strippedName)) {
            throw duplicatedName();
        }
        return repository.save(new ExpenseClassification(userId, strippedName, clock.instant()));
    }

    @Transactional
    public ExpenseClassification update(Long userId, Long id, String name) {
        ExpenseClassification classification = repository.findByIdAndUserId(id, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Classificação de gasto não encontrada."));
        String strippedName = name.strip();
        if (repository.existsByUserIdAndNameIgnoreCaseAndIdNot(userId, strippedName, id)) {
            throw duplicatedName();
        }
        classification.setName(strippedName);
        return repository.save(classification);
    }

    private static ConflictException duplicatedName() {
        return new ConflictException("Já existe uma classificação de gasto com este nome.");
    }

}
