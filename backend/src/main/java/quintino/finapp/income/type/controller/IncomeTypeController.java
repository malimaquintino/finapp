package quintino.finapp.income.type.controller;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import quintino.finapp.income.type.service.IncomeTypeService;

import java.util.List;

@RestController
@RequestMapping("/api/income-types")
class IncomeTypeController {

    private final IncomeTypeService service;

    IncomeTypeController(IncomeTypeService service) {
        this.service = service;
    }

    @GetMapping
    List<IncomeTypeResponse> findAll() {
        return service.findAll().stream()
                .map(IncomeTypeResponse::from)
                .toList();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    IncomeTypeResponse create(@Valid @RequestBody IncomeTypeRequest request) {
        return IncomeTypeResponse.from(service.create(request.name(), request.nature()));
    }

    @PutMapping("/{id}")
    IncomeTypeResponse update(@PathVariable Long id, @Valid @RequestBody IncomeTypeRequest request) {
        return IncomeTypeResponse.from(service.update(id, request.name(), request.nature()));
    }

}
