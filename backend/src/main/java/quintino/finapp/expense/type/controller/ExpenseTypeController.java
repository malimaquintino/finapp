package quintino.finapp.expense.type.controller;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import quintino.finapp.expense.type.service.ExpenseTypeService;

import java.util.List;

@RestController
@RequestMapping("/api/expense-types")
class ExpenseTypeController {

    private final ExpenseTypeService service;

    ExpenseTypeController(ExpenseTypeService service) {
        this.service = service;
    }

    @GetMapping
    List<ExpenseTypeListItemResponse> findAll() {
        return service.findAll().stream()
                .map(ExpenseTypeListItemResponse::from)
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

}
