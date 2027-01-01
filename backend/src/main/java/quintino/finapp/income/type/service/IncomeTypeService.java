package quintino.finapp.income.type.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import quintino.finapp.income.type.entity.IncomeNature;
import quintino.finapp.income.type.entity.IncomeType;
import quintino.finapp.income.type.repository.IncomeTypeRepository;
import quintino.finapp.shared.error.ConflictException;
import quintino.finapp.shared.error.ResourceNotFoundException;

import java.time.Clock;
import java.util.Collection;
import java.util.List;

@Service
public class IncomeTypeService {

    private final IncomeTypeRepository repository;
    private final Clock clock;

    IncomeTypeService(IncomeTypeRepository repository, Clock clock) {
        this.repository = repository;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public List<IncomeType> findAll(Long userId) {
        return repository.findAllByUserIdOrderByNameAsc(userId);
    }

    @Transactional(readOnly = true)
    public List<IncomeType> findAllByIds(Long userId, Collection<Long> ids) {
        return repository.findAllByUserIdAndIdIn(userId, ids);
    }

    @Transactional(readOnly = true)
    public boolean existsById(Long userId, Long id) {
        return repository.existsByIdAndUserId(id, userId);
    }

    /** The nature is optional and may be null. */
    @Transactional
    public IncomeType create(Long userId, String name, IncomeNature nature) {
        String strippedName = name.strip();
        if (repository.existsByUserIdAndNameIgnoreCase(userId, strippedName)) {
            throw duplicatedName();
        }
        return repository.save(new IncomeType(userId, strippedName, nature, clock.instant()));
    }

    /** Replaces both values: a null nature removes the current one. */
    @Transactional
    public IncomeType update(Long userId, Long id, String name, IncomeNature nature) {
        IncomeType type = repository.findByIdAndUserId(id, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Tipo de receita não encontrado."));
        String strippedName = name.strip();
        if (repository.existsByUserIdAndNameIgnoreCaseAndIdNot(userId, strippedName, id)) {
            throw duplicatedName();
        }
        type.setName(strippedName);
        type.setNature(nature);
        return repository.save(type);
    }

    private static ConflictException duplicatedName() {
        return new ConflictException("Já existe um tipo de receita com este nome.");
    }

}
