package quintino.finapp.income.entry.controller;

import jakarta.validation.Valid;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import quintino.finapp.income.entry.service.IncomeService;
import quintino.finapp.shared.PageResponse;

import java.util.List;

@RestController
@RequestMapping("/api/incomes")
class IncomeController {

    private final IncomeService service;

    IncomeController(IncomeService service) {
        this.service = service;
    }

    @GetMapping
    PageResponse<IncomeListItemResponse> findAll(@Valid @ParameterObject IncomeFilterRequest filter) {
        return PageResponse.from(service
                .findAll(filter.year(), filter.month(), filter.typeId(), filter.page(), filter.size())
                .map(IncomeListItemResponse::from));
    }

    @GetMapping("/{id}")
    IncomeResponse findById(@PathVariable Long id) {
        return IncomeResponse.from(service.findById(id));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    List<IncomeResponse> create(@Valid @RequestBody IncomeCreateRequest request) {
        return service.create(request.typeId(), request.amount(), request.entryDate(), request.description(),
                        request.recurrenceCount()).stream()
                .map(IncomeResponse::from)
                .toList();
    }

    @PutMapping("/{id}")
    IncomeResponse update(@PathVariable Long id, @Valid @RequestBody IncomeUpdateRequest request) {
        return IncomeResponse.from(service.update(id, request.typeId(), request.amount(), request.entryDate(),
                request.description()));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void delete(@PathVariable Long id) {
        service.delete(id);
    }

}
