package quintino.finapp.user.controller;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import quintino.finapp.shared.validation.MaxBytes;
import quintino.finapp.shared.validation.NoNullCharacter;

public record RegisterRequest(
        @NotBlank
        @Size(max = 100, message = "deve ter no máximo {max} caracteres")
        @NoNullCharacter
        String name,

        @NotBlank
        @Size(max = 254, message = "deve ter no máximo {max} caracteres")
        @Email
        @NoNullCharacter
        String email,

        // 72 bytes is the limit of BCrypt
        @NotNull
        @Size(min = 8, message = "deve ter no mínimo {min} caracteres")
        @MaxBytes(72)
        String password) {

    /** Spaces around the email are accepted, so they are removed before the validation. */
    public RegisterRequest {
        email = email == null ? null : email.strip();
    }

    /** Keeps the password out of the logs. */
    @Override
    public String toString() {
        return "RegisterRequest[]";
    }

}
