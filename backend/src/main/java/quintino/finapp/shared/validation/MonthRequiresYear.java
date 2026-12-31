package quintino.finapp.shared.validation;

import jakarta.validation.Constraint;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import jakarta.validation.Payload;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/** The error is reported on the month, a parameter that the client knows. */
@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
@Constraint(validatedBy = MonthRequiresYear.Validator.class)
public @interface MonthRequiresYear {

    String message() default "informe o ano para filtrar por mês";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};

    class Validator implements ConstraintValidator<MonthRequiresYear, YearMonthFilter> {

        @Override
        public boolean isValid(YearMonthFilter filter, ConstraintValidatorContext context) {
            if (filter.month() == null || filter.year() != null) {
                return true;
            }
            context.disableDefaultConstraintViolation();
            context.buildConstraintViolationWithTemplate(context.getDefaultConstraintMessageTemplate())
                    .addPropertyNode("month")
                    .addConstraintViolation();
            return false;
        }

    }

}
