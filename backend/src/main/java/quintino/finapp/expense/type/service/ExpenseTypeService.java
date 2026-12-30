package quintino.finapp.expense.type.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import quintino.finapp.expense.classification.entity.ExpenseClassification;
import quintino.finapp.expense.classification.service.ExpenseClassificationService;
import quintino.finapp.expense.type.entity.ExpenseType;
import quintino.finapp.expense.type.repository.ExpenseTypeRepository;
import quintino.finapp.shared.error.BusinessRuleException;
import quintino.finapp.shared.error.ConflictException;
import quintino.finapp.shared.error.ResourceNotFoundException;

import java.time.Clock;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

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
    public List<ClassifiedExpenseType> findAll() {
        List<ExpenseType> types = repository.findAllByOrderByNameAsc();
        Map<Long, String> classificationNames = findClassificationNames(types);
        return types.stream()
                .map(type -> new ClassifiedExpenseType(type, classificationNames.get(type.getClassificationId())))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<ExpenseType> findAllByIds(Collection<Long> ids) {
        return repository.findAllById(ids);
    }

    @Transactional(readOnly = true)
    public boolean existsById(Long id) {
        return repository.existsById(id);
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

    /** Loads every name at once, to avoid one query per type. */
    private Map<Long, String> findClassificationNames(List<ExpenseType> types) {
        Set<Long> ids = types.stream()
                .map(ExpenseType::getClassificationId)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
        return classificationService.findAllByIds(ids).stream()
                .collect(Collectors.toMap(ExpenseClassification::getId, ExpenseClassification::getName));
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
