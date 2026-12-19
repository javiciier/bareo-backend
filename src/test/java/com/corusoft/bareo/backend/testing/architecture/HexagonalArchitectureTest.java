/*
 * Copyright (c) 2026 Bareo. All rights reserved.
 *
 * This software is the proprietary and confidential property of the author.
 * Unauthorized copying, distribution, or use is strictly prohibited.
 */
package com.corusoft.bareo.backend.testing.architecture;

import static com.corusoft.bareo.backend.testing.architecture.ArchUnitConfiguration.javaClassesLoader;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;
import static com.tngtech.archunit.library.Architectures.layeredArchitecture;

import com.corusoft.bareo.backend.testing.config.annotation.architecture.ArchitectureTest;
import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchRule;
import com.tngtech.archunit.library.Architectures.LayeredArchitecture;
import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@ArchitectureTest
public class HexagonalArchitectureTest {

    private static final JavaClasses PROJECT_CLASSES = javaClassesLoader();

    LayeredArchitecture HEXAGONAL_ARCHITECTURE_DEFINITION = layeredArchitecture()
        .consideringAllDependencies()
        .optionalLayer("Domain").definedBy("..domain..")
        .optionalLayer("Application").definedBy("..application..")
        .optionalLayer("Infrastructure").definedBy("..infrastructure..")
        .optionalLayer("Presentation").definedBy("..presentation..")
        .optionalLayer("Shared").definedBy("..shared..");


    @Test
    void ensure_hexagonal_architecture_is_respected() {
        // Declare dependencies between layers
        HEXAGONAL_ARCHITECTURE_DEFINITION
            .whereLayer("Domain").mayOnlyBeAccessedByLayers( "Application", "Infrastructure", "Presentation", "Shared")
            .check(PROJECT_CLASSES);
        HEXAGONAL_ARCHITECTURE_DEFINITION.whereLayer("Shared")
            .mayOnlyBeAccessedByLayers("Domain", "Application", "Infrastructure", "Presentation")
            .check(PROJECT_CLASSES);
        HEXAGONAL_ARCHITECTURE_DEFINITION.whereLayer("Application")
            .mayOnlyBeAccessedByLayers("Application", "Infrastructure", "Presentation")
            .check(PROJECT_CLASSES);
        HEXAGONAL_ARCHITECTURE_DEFINITION.whereLayer("Infrastructure")
            .mayOnlyBeAccessedByLayers("Infrastructure", "Presentation", "Shared")
            .check(PROJECT_CLASSES);
    }

    @Test
    void springbootapplication_should_be_placed_in_root() {
        ArchRule rule = classes()
            .that()
            .areAnnotatedWith(SpringBootApplication.class)
            .should()
            .resideOutsideOfPackages(
                "..domain..",
                "..application..",
                "..infrastructure..",
                "..presentation..",
                "..testing.."
            ).allowEmptyShould(true)
            .because(
                "@SpringBootApplication must be placed in root package instead of any hexagonal architecture package"
            );

        rule.check(PROJECT_CLASSES);
    }

    @Test
    void domain_should_not_depend_on_other_layers() {
        ArchRule rule = noClasses()
            .that()
            .resideInAPackage("..domain..")
            .should()
            .dependOnClassesThat()
            .resideInAnyPackage(
                "..application..",
                "..infrastructure..",
                "..presentation..",
                "..testing.."
            ).because(
                "Domain classes never should depend on other layers"
            );
    }

    @Test
    void application_should_only_depend_on_domain_and_shared() {
        ArchRule rule = noClasses()
            .that()
            .resideInAPackage("..application..")
            .should()
            .dependOnClassesThat()
            .resideInAnyPackage("..infrastructure..", "..presentation..", "..shared..")
            .because(
                "Application classes should only depend on Domain classes"
            );

        rule.check(PROJECT_CLASSES);
    }

    @ArchTest
    void shared_should_be_independent() {
        ArchRule rule = noClasses()
            .that()
            .resideInAPackage("..shared..")
            .should()
            .dependOnClassesThat()
            .resideInAnyPackage(
                "..domain..",
                "..application..",
                "..infrastructure..",
                "..presentation..",
                "..testing.."
            ).because(
                "Shared classes should be independent"
            );

        rule.check(PROJECT_CLASSES);
    }

    @ArchTest
    void testing_should_be_independent() {
        ArchRule rule = noClasses()
            .that()
            .resideInAnyPackage("..domain..", "..application..", "..infrastructure..", "..presentation..")
            .should()
            .dependOnClassesThat()
            .resideInAPackage("..testing..")
            .because(
                "Testing classes are not required for implementation"
            );

        rule.check(PROJECT_CLASSES);
    }
}
