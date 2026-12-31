package quintino.finapp.shared.validation;

import jakarta.validation.Constraint;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import jakarta.validation.Payload;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;
import java.time.LocalDate;

/** Rejects dates that can only be typing mistakes, such as year 26 instead of 2026. Null is valid. */
@Target(ElementType.FIELD)
@Retention(RetentionPolicy.RUNTIME)
@Constraint(validatedBy = EntryDateRange.Validator.class)
public @interface EntryDateRange {

    int MIN_YEAR = 2000;
    int MAX_YEAR = 2100;

    String message() default "deve ter o ano entre " + MIN_YEAR + " e " + MAX_YEAR;

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};

    class Validator implements ConstraintValidator<EntryDateRange, LocalDate> {

        @Override
        public boolean isValid(LocalDate date, ConstraintValidatorContext context) {
            return date == null || (date.getYear() >= MIN_YEAR && date.getYear() <= MAX_YEAR);
        }

    }

}
