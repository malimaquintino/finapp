package quintino.finapp.expense.entry.controller;

import jakarta.validation.Valid;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import quintino.finapp.expense.entry.service.ExpenseService;
import quintino.finapp.shared.PageResponse;

import java.util.List;

@RestController
@RequestMapping("/api/expenses")
class ExpenseController {

    private final ExpenseService service;

    ExpenseController(ExpenseService service) {
        this.service = service;
    }

    @GetMapping
    PageResponse<ExpenseListItemResponse> findAll(@Valid @ParameterObject ExpenseFilterRequest filter) {
        return PageResponse.from(service
                .findAll(filter.year(), filter.month(), filter.typeId(), filter.page(), filter.size())
                .map(ExpenseListItemResponse::from));
    }

    @GetMapping("/{id}")
    ExpenseResponse findById(@PathVariable Long id) {
        return ExpenseResponse.from(service.findById(id));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    List<ExpenseResponse> create(@Valid @RequestBody ExpenseCreateRequest request) {
        return service.create(request.typeId(), request.amount(), request.entryDate(), request.description(),
                        request.recurrenceCount()).stream()
                .map(ExpenseResponse::from)
                .toList();
    }

    @PutMapping("/{id}")
    ExpenseResponse update(@PathVariable Long id, @Valid @RequestBody ExpenseUpdateRequest request) {
        return ExpenseResponse.from(service.update(id, request.typeId(), request.amount(), request.entryDate(),
                request.description()));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void delete(@PathVariable Long id) {
        service.delete(id);
    }

}
