package quintino.finapp.income.type.controller;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import quintino.finapp.income.type.service.IncomeTypeService;
import quintino.finapp.shared.security.CurrentUserProvider;

import java.util.List;

@RestController
@RequestMapping("/api/income-types")
class IncomeTypeController {

    private final IncomeTypeService service;
    private final CurrentUserProvider currentUserProvider;

    IncomeTypeController(IncomeTypeService service, CurrentUserProvider currentUserProvider) {
        this.service = service;
        this.currentUserProvider = currentUserProvider;
    }

    @GetMapping
    List<IncomeTypeResponse> findAll() {
        return service.findAll(currentUserProvider.getUserId()).stream()
                .map(IncomeTypeResponse::from)
                .toList();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    IncomeTypeResponse create(@Valid @RequestBody IncomeTypeRequest request) {
        return IncomeTypeResponse.from(service.create(currentUserProvider.getUserId(), request.name(),
                request.nature()));
    }

    @PutMapping("/{id}")
    IncomeTypeResponse update(@PathVariable Long id, @Valid @RequestBody IncomeTypeRequest request) {
        return IncomeTypeResponse.from(service.update(currentUserProvider.getUserId(), id, request.name(),
                request.nature()));
    }

}
