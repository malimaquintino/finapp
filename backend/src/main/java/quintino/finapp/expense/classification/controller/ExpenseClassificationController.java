package quintino.finapp.expense.classification.controller;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import quintino.finapp.expense.classification.service.ExpenseClassificationService;

import java.util.List;

@RestController
@RequestMapping("/api/expense-classifications")
class ExpenseClassificationController {

    private final ExpenseClassificationService service;

    ExpenseClassificationController(ExpenseClassificationService service) {
        this.service = service;
    }

    @GetMapping
    List<ExpenseClassificationResponse> findAll() {
        return service.findAll().stream()
                .map(ExpenseClassificationResponse::from)
                .toList();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    ExpenseClassificationResponse create(@Valid @RequestBody ExpenseClassificationRequest request) {
        return ExpenseClassificationResponse.from(service.create(request.name()));
    }

    @PutMapping("/{id}")
    ExpenseClassificationResponse update(@PathVariable Long id,
                                         @Valid @RequestBody ExpenseClassificationRequest request) {
        return ExpenseClassificationResponse.from(service.update(id, request.name()));
    }

}
