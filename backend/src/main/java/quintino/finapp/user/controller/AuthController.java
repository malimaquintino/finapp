package quintino.finapp.user.controller;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import quintino.finapp.shared.security.CurrentUserProvider;
import quintino.finapp.user.service.UserService;

/** Login and logout are not here: Spring Security answers them, as configured in SecurityConfig. */
@RestController
@RequestMapping("/api/auth")
class AuthController {

    private final UserService service;
    private final CurrentUserProvider currentUserProvider;

    AuthController(UserService service, CurrentUserProvider currentUserProvider) {
        this.service = service;
        this.currentUserProvider = currentUserProvider;
    }

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    UserResponse register(@Valid @RequestBody RegisterRequest request) {
        return UserResponse.from(service.register(request.name(), request.email(), request.password()));
    }

    @GetMapping("/me")
    UserResponse me() {
        return UserResponse.from(service.findById(currentUserProvider.getUserId()));
    }

}
