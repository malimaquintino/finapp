package quintino.finapp.expense.type.controller;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import quintino.finapp.expense.type.service.ExpenseTypeService;
import quintino.finapp.shared.security.CurrentUserProvider;

import java.util.List;

@RestController
@RequestMapping("/api/expense-types")
class ExpenseTypeController {

    private final ExpenseTypeService service;
    private final CurrentUserProvider currentUserProvider;

    ExpenseTypeController(ExpenseTypeService service, CurrentUserProvider currentUserProvider) {
        this.service = service;
        this.currentUserProvider = currentUserProvider;
    }

    @GetMapping
    List<ExpenseTypeListItemResponse> findAll() {
        return service.findAll(currentUserProvider.getUserId()).stream()
                .map(ExpenseTypeListItemResponse::from)
                .toList();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    ExpenseTypeResponse create(@Valid @RequestBody ExpenseTypeRequest request) {
        return ExpenseTypeResponse.from(service.create(currentUserProvider.getUserId(), request.name(),
                request.classificationId()));
    }

    @PutMapping("/{id}")
    ExpenseTypeResponse update(@PathVariable Long id, @Valid @RequestBody ExpenseTypeRequest request) {
        return ExpenseTypeResponse.from(service.update(currentUserProvider.getUserId(), id, request.name(),
                request.classificationId()));
    }

}
