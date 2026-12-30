package io.github.raphaelfurtado.orderplatform.order;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;
import static org.assertj.core.api.Assertions.assertThat;

import archfixture.application.ApplicationUsingAdapter;
import archfixture.domain.DomainUsingSpring;
import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.lang.ArchRule;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class ArchitectureTest {

    // allowEmptyShould: the packages only exist once the first feature is added.
    private static final ArchRule DOMAIN_IS_INDEPENDENT = noClasses()
            .that().resideInAPackage("..domain..")
            .should().dependOnClassesThat().resideInAnyPackage(
                    "org.springframework..", "jakarta.persistence..", "org.hibernate..", "org.apache.kafka..",
                    "..application..", "..adapter..")
            .allowEmptyShould(true);

    private static final ArchRule APPLICATION_DOES_NOT_USE_ADAPTERS = noClasses()
            .that().resideInAPackage("..application..")
            .should().dependOnClassesThat().resideInAPackage("..adapter..")
            .allowEmptyShould(true);

    private static final JavaClasses PRODUCTION_CLASSES = new ClassFileImporter()
            .withImportOption(ImportOption.Predefined.DO_NOT_INCLUDE_TESTS)
            .importPackagesOf(OrderServiceApplication.class);

    @Test
    void shouldKeepDomainIndependent() {
        DOMAIN_IS_INDEPENDENT.check(PRODUCTION_CLASSES);
    }

    @Test
    void shouldKeepApplicationAwayFromAdapters() {
        APPLICATION_DOES_NOT_USE_ADAPTERS.check(PRODUCTION_CLASSES);
    }

    @Test
    @DisplayName("CA-05: a domain class that uses Spring is a violation")
    void shouldDetectSpringInDomain() {
        JavaClasses classes = new ClassFileImporter().importClasses(DomainUsingSpring.class);

        assertThat(DOMAIN_IS_INDEPENDENT.evaluate(classes).hasViolation()).isTrue();
    }

    @Test
    @DisplayName("CA-06: an application class that uses an adapter is a violation")
    void shouldDetectAdapterInApplication() {
        JavaClasses classes = new ClassFileImporter().importClasses(ApplicationUsingAdapter.class);

        assertThat(APPLICATION_DOES_NOT_USE_ADAPTERS.evaluate(classes).hasViolation()).isTrue();
    }
}
