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
    public List<IncomeType> findAll() {
        return repository.findAllByOrderByNameAsc();
    }

    @Transactional(readOnly = true)
    public List<IncomeType> findAllByIds(Collection<Long> ids) {
        return repository.findAllById(ids);
    }

    @Transactional(readOnly = true)
    public boolean existsById(Long id) {
        return repository.existsById(id);
    }

    /** The nature is optional and may be null. */
    @Transactional
    public IncomeType create(String name, IncomeNature nature) {
        String strippedName = name.strip();
        if (repository.existsByNameIgnoreCase(strippedName)) {
            throw duplicatedName();
        }
        return repository.save(new IncomeType(strippedName, nature, clock.instant()));
    }

    /** Replaces both values: a null nature removes the current one. */
    @Transactional
    public IncomeType update(Long id, String name, IncomeNature nature) {
        IncomeType type = repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Tipo de receita não encontrado."));
        String strippedName = name.strip();
        if (repository.existsByNameIgnoreCaseAndIdNot(strippedName, id)) {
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
