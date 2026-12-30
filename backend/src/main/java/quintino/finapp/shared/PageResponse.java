package quintino.finapp.shared;

import org.springframework.data.domain.Page;

import java.util.List;

/** Format of every paginated listing. The first page is 0. */
public record PageResponse<T>(List<T> items, int page, int size, long totalItems, int totalPages) {

    public static <T> PageResponse<T> from(Page<T> page) {
        return new PageResponse<>(page.getContent(), page.getNumber(), page.getSize(), page.getTotalElements(),
                page.getTotalPages());
    }

}
