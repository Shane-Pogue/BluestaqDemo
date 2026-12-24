package com.example.demo;

import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.domain.JavaModifier;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import org.junit.jupiter.api.Test;
import org.springframework.web.bind.annotation.RestController;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.*;

final class WdcsArchitectureTest {

    private final JavaClasses importedClasses = new ClassFileImporter()
            .withImportOption(ImportOption.Predefined.DO_NOT_INCLUDE_TESTS)
            .importPackages("com.example.demo");

    @Test
    void abs1_domainClassesMustNotUseFrameworkAnnotations() {
        noClasses().that().resideInAPackage("..domain..")
                .should().beAnnotatedWith(Entity.class)
                .orShould().beAnnotatedWith(Table.class)
                .check(importedClasses);

        noClasses().that().resideInAPackage("..domain..")
                .should().dependOnClassesThat().resideInAnyPackage(
                        "jakarta.persistence..",
                        "org.springframework..",
                        "com.fasterxml.jackson.."
                )
                .check(importedClasses);
    }

    @Test
    void enc3_controllersMustNotDependOnEntitiesOrInfrastructure() {
        noClasses().that().areAnnotatedWith(RestController.class)
                .should().dependOnClassesThat().resideInAnyPackage("..entity..", "..infrastructure..")
                .check(importedClasses);
    }

    @Test
    void dip5_servicesMustNotDependOnEntitiesOrInfrastructure() {
        noClasses().that().resideInAPackage("..service..")
                .should().dependOnClassesThat().resideInAnyPackage("..entity..", "..infrastructure..")
                .check(importedClasses);
    }

    @Test
    void inh3_applicationClassesMustBeFinalUnlessSpringProxiedOrAbstract() {
        classes().that().resideInAnyPackage("..domain..", "..dto..", "..entity..", "..infrastructure..")
                .and().areTopLevelClasses()
                .and().areNotInterfaces()
                .and().areNotEnums()
                .and().doNotHaveModifier(JavaModifier.ABSTRACT)
                .and().areNotAnnotatedWith(org.springframework.stereotype.Component.class)
                .and().areNotAnnotatedWith(org.springframework.stereotype.Service.class)
                .and().areNotAnnotatedWith(org.springframework.stereotype.Repository.class)
                .should().haveModifier(JavaModifier.FINAL)
                .check(importedClasses);
    }

    @Test
    void enc1_allInstanceFieldsMustBePrivateOrProtected() {
        fields().that().areDeclaredInClassesThat().resideInAPackage("com.example.demo..")
                .and().areNotStatic()
                .should().bePrivate()
                .orShould().beProtected()
                .check(importedClasses);
    }
}
