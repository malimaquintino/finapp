package quintino.finapp.expense.classification.controller;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import quintino.finapp.expense.classification.service.ExpenseClassificationService;
import quintino.finapp.shared.security.CurrentUserProvider;

import java.util.List;

@RestController
@RequestMapping("/api/expense-classifications")
class ExpenseClassificationController {

    private final ExpenseClassificationService service;
    private final CurrentUserProvider currentUserProvider;

    ExpenseClassificationController(ExpenseClassificationService service, CurrentUserProvider currentUserProvider) {
        this.service = service;
        this.currentUserProvider = currentUserProvider;
    }

    @GetMapping
    List<ExpenseClassificationResponse> findAll() {
        return service.findAll(currentUserProvider.getUserId()).stream()
                .map(ExpenseClassificationResponse::from)
                .toList();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    ExpenseClassificationResponse create(@Valid @RequestBody ExpenseClassificationRequest request) {
        return ExpenseClassificationResponse.from(service.create(currentUserProvider.getUserId(), request.name()));
    }

    @PutMapping("/{id}")
    ExpenseClassificationResponse update(@PathVariable Long id,
                                         @Valid @RequestBody ExpenseClassificationRequest request) {
        return ExpenseClassificationResponse.from(service.update(currentUserProvider.getUserId(), id, request.name()));
    }

}
