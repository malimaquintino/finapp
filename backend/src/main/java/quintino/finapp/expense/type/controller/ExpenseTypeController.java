package quintino.finapp.expense.type.controller;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import quintino.finapp.expense.classification.entity.ExpenseClassification;
import quintino.finapp.expense.classification.service.ExpenseClassificationService;
import quintino.finapp.expense.type.entity.ExpenseType;
import quintino.finapp.expense.type.service.ExpenseTypeService;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/expense-types")
class ExpenseTypeController {

    private final ExpenseTypeService service;
    private final ExpenseClassificationService classificationService;

    ExpenseTypeController(ExpenseTypeService service, ExpenseClassificationService classificationService) {
        this.service = service;
        this.classificationService = classificationService;
    }

    @GetMapping
    List<ExpenseTypeListItemResponse> findAll() {
        List<ExpenseType> types = service.findAll();
        Map<Long, String> classificationNames = findClassificationNames(types);
        return types.stream()
                .map(type -> ExpenseTypeListItemResponse.from(type,
                        classificationNames.get(type.getClassificationId())))
                .toList();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    ExpenseTypeResponse create(@Valid @RequestBody ExpenseTypeRequest request) {
        return ExpenseTypeResponse.from(service.create(request.name(), request.classificationId()));
    }

    @PutMapping("/{id}")
    ExpenseTypeResponse update(@PathVariable Long id, @Valid @RequestBody ExpenseTypeRequest request) {
        return ExpenseTypeResponse.from(service.update(id, request.name(), request.classificationId()));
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

}
