package quintino.finapp.shared.validation;

/** A listing filter with an optional period. See {@link MonthRequiresYear}. */
public interface YearMonthFilter {

    Integer year();

    Integer month();

}
