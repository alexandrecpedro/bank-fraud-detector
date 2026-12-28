package com.ai.ml.weka.fraud;

import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchRule;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;
import static com.tngtech.archunit.library.dependencies.SlicesRuleDefinition.slices;

@AnalyzeClasses(packages = ArchitectureTest.ROOT, importOptions = ImportOption.DoNotIncludeTests.class)
class ArchitectureTest {
    static final String ROOT = "com.ai.ml.weka.fraud";

    private static final String JAVA = "java..";
    private static final String DOMAIN = ROOT + ".domain..";
    private static final String APPLICATION = ROOT + ".application..";
    private static final String SERVICES = ROOT + ".application.service..";
    private static final String PORTS = ROOT + ".application.port..";
    private static final String INFRASTRUCTURE = ROOT + ".infrastructure..";
    private static final String PRESENTATION = ROOT + ".presentation..";

    @ArchTest
    static final ArchRule domainIsPlainJava = classes()
        .that().resideInAPackage(DOMAIN)
        .should().onlyDependOnClassesThat().resideInAnyPackage(JAVA, DOMAIN);

    @ArchTest
    static final ArchRule applicationOnlyKnowsTheDomain = classes()
        .that().resideInAPackage(APPLICATION)
        .should().onlyDependOnClassesThat().resideInAnyPackage(
            JAVA,
            DOMAIN,
            APPLICATION,
            "org.slf4j..",
            "org.springframework.stereotype..",
            "io.micrometer.core.instrument..");

    @ArchTest
    static final ArchRule servicesAreUsedOnlyThroughPorts = noClasses()
        .that().resideOutsideOfPackage(SERVICES)
        .should().dependOnClassesThat().resideInAPackage(SERVICES);

    @ArchTest
    static final ArchRule presentationDoesNotKnowInfrastructure = noClasses()
        .that().resideInAPackage(PRESENTATION)
        .should().dependOnClassesThat().resideInAPackage(INFRASTRUCTURE);

    @ArchTest
    static final ArchRule infrastructureDoesNotKnowPresentation = noClasses()
        .that().resideInAPackage(INFRASTRUCTURE)
        .should().dependOnClassesThat().resideInAPackage(PRESENTATION);

    @ArchTest
    static final ArchRule layersAreFreeOfCycles = slices()
        .matching(ROOT + ".(*)..")
        .should().beFreeOfCycles();

    @ArchTest
    static final ArchRule portsAreInterfaces = classes()
        .that().resideInAPackage(PORTS)
        .should().beInterfaces();

    @ArchTest
    static final ArchRule interfacesStartWithI = classes()
        .that().areInterfaces().and().areNotAnnotations()
        .and().resideInAPackage(PORTS)
        .should().haveSimpleNameStartingWith("I");

    @ArchTest
    static final ArchRule enumsStartWithE = classes()
        .that().areEnums()
        .should().haveSimpleNameStartingWith("E");
}
