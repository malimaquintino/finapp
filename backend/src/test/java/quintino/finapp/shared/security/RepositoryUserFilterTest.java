package quintino.finapp.shared.security;

import static org.assertj.core.api.Assertions.assertThat;

import java.lang.reflect.Method;
import java.lang.reflect.Parameter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.AnnotatedBeanDefinition;
import org.springframework.context.annotation.ClassPathScanningCandidateComponentProvider;
import org.springframework.core.type.filter.AssignableTypeFilter;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import quintino.finapp.user.repository.UserRepository;

/** Examines every repository, so it also covers the ones created in the future. */
class RepositoryUserFilterTest {

    /** They receive an entity, which already has its owner. */
    private static final Set<String> ENTITY_METHODS = Set.of("save", "saveAll", "delete");

    @Test
    void shouldNotInheritQueriesWithoutUser() throws Exception {
        assertThat(repositories()).hasSize(5).allSatisfy(repository ->
                // JpaRepository and CrudRepository have findById, findAll and deleteById
                assertThat(repository.getInterfaces()).containsExactly(Repository.class));
    }

    @Test
    void shouldFilterEveryQueryByUser() throws Exception {
        List<String> withoutFilter = new ArrayList<>();
        for (Class<?> repository : repositories()) {
            for (Method method : repository.getDeclaredMethods()) {
                if (!ENTITY_METHODS.contains(method.getName()) && !filtersByUser(method)) {
                    withoutFilter.add(repository.getSimpleName() + "." + method.getName());
                }
            }
        }

        assertThat(withoutFilter).isEmpty();
    }

    private static boolean filtersByUser(Method method) {
        String name = method.getName();
        boolean receivesUser = Arrays.stream(method.getParameters()).map(Parameter::getName).anyMatch("userId"::equals);
        Query query = method.getAnnotation(Query.class);
        boolean usesUser = query == null
                // An "Or" in the name, except "OrderBy", would return records that do not match the user
                ? name.matches(".*(By|And)UserId(And.*|OrderBy.*)?") && !name.matches(".*[a-z]Or(?!derBy)[A-Z].*")
                : query.value().contains(".userId = :userId") || query.value().contains("user_id = :userId");
        return receivesUser && usesUser;
    }

    private static List<Class<?>> repositories() throws ClassNotFoundException {
        ClassPathScanningCandidateComponentProvider scanner = new ClassPathScanningCandidateComponentProvider(false) {
            @Override
            protected boolean isCandidateComponent(AnnotatedBeanDefinition definition) {
                return definition.getMetadata().isInterface();
            }
        };
        scanner.addIncludeFilter(new AssignableTypeFilter(Repository.class));
        List<Class<?>> repositories = new ArrayList<>();
        for (var definition : scanner.findCandidateComponents("quintino.finapp")) {
            Class<?> repository = Class.forName(definition.getBeanClassName());
            // The login searches for a user before knowing who it is
            if (repository != UserRepository.class) {
                repositories.add(repository);
            }
        }
        return repositories;
    }

}
