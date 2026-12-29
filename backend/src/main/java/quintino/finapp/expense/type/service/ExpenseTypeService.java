package quintino.finapp.expense.type.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import quintino.finapp.expense.classification.service.ExpenseClassificationService;
import quintino.finapp.expense.type.entity.ExpenseType;
import quintino.finapp.expense.type.repository.ExpenseTypeRepository;
import quintino.finapp.shared.error.BusinessRuleException;
import quintino.finapp.shared.error.ConflictException;
import quintino.finapp.shared.error.ResourceNotFoundException;

import java.time.Clock;
import java.util.List;

@Service
public class ExpenseTypeService {

    private final ExpenseTypeRepository repository;
    private final ExpenseClassificationService classificationService;
    private final Clock clock;

    ExpenseTypeService(ExpenseTypeRepository repository, ExpenseClassificationService classificationService,
            Clock clock) {
        this.repository = repository;
        this.classificationService = classificationService;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public List<ExpenseType> findAll() {
        return repository.findAllByOrderByNameAsc();
    }

    /** The classification is optional: null creates an unclassified type. */
    @Transactional
    public ExpenseType create(String name, Long classificationId) {
        validateClassification(classificationId);
        String strippedName = name.strip();
        if (repository.existsByNameIgnoreCase(strippedName)) {
            throw duplicatedName();
        }
        return repository.save(new ExpenseType(strippedName, classificationId, clock.instant()));
    }

    /** Replaces both values: a null classification removes the current one. */
    @Transactional
    public ExpenseType update(Long id, String name, Long classificationId) {
        ExpenseType type = repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Tipo de gasto não encontrado."));
        validateClassification(classificationId);
        String strippedName = name.strip();
        if (repository.existsByNameIgnoreCaseAndIdNot(strippedName, id)) {
            throw duplicatedName();
        }
        type.setName(strippedName);
        type.setClassificationId(classificationId);
        return repository.save(type);
    }

    private void validateClassification(Long classificationId) {
        if (classificationId != null && !classificationService.existsById(classificationId)) {
            throw new BusinessRuleException("A classificação de gasto informada não existe.");
        }
    }

    private static ConflictException duplicatedName() {
        return new ConflictException("Já existe um tipo de gasto com este nome.");
    }

}
