package com.blossom.ecomm;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;
import static com.tngtech.archunit.library.dependencies.SlicesRuleDefinition.slices;

import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchRule;

@AnalyzeClasses(
    packages = "com.blossom.ecomm",
    importOptions = ImportOption.DoNotIncludeTests.class)
class ArchitectureTest {

  @ArchTest
  static final ArchRule domainIsFrameworkFree =
      noClasses()
          .that()
          .resideInAPackage("..domain..")
          .should()
          .dependOnClassesThat()
          .resideInAnyPackage(
              "org.springframework..",
              "jakarta..",
              "org.hibernate..",
              "..application..",
              "..infrastructure..",
              "..presentation..");

  @ArchTest
  static final ArchRule applicationDoesNotKnowFrameworksOrAdapters =
      noClasses()
          .that()
          .resideInAPackage("..application..")
          .should()
          .dependOnClassesThat()
          .resideInAnyPackage(
              "org.springframework..",
              "jakarta..",
              "org.hibernate..",
              "..infrastructure..",
              "..presentation..");

  @ArchTest
  static final ArchRule presentationDoesNotReachPersistence =
      noClasses()
          .that()
          .resideInAPackage("..presentation..")
          .should()
          .dependOnClassesThat()
          .resideInAPackage("..infrastructure..");

  @ArchTest
  static final ArchRule modulesHaveNoCycles =
      slices().matching("com.blossom.ecomm.(*)..").should().beFreeOfCycles();

  @ArchTest
  static final ArchRule identityIsIndependent =
      independent("identity", "catalog", "inventory", "orders");

  @ArchTest
  static final ArchRule catalogIsIndependent =
      independent("catalog", "identity", "inventory", "orders");

  @ArchTest
  static final ArchRule inventoryOnlyMayUseCatalog =
      independent("inventory", "identity", "orders");

  @ArchTest static final ArchRule ordersDoesNotUseIdentity = independent("orders", "identity");

  @ArchTest
  static final ArchRule catalogInternalsAreHidden = hidden("catalog");

  @ArchTest
  static final ArchRule inventoryInternalsAreHidden = hidden("inventory");

  // Modules talk to each other only through their infrastructure adapters (ADR 0004), so that
  // splitting one into a service means replacing adapters, not use cases.
  @ArchTest
  static final ArchRule inventoryCrossesModulesOnlyInInfrastructure =
      onlyInfrastructureReaches("inventory", "identity", "catalog", "orders");

  @ArchTest
  static final ArchRule ordersCrossesModulesOnlyInInfrastructure =
      onlyInfrastructureReaches("orders", "identity", "catalog", "inventory");

  private static ArchRule onlyInfrastructureReaches(String module, String... others) {
    String root = "com.blossom.ecomm." + module;
    String[] packages = new String[others.length];
    for (int i = 0; i < others.length; i++) {
      packages[i] = "com.blossom.ecomm." + others[i] + "..";
    }
    return noClasses()
        .that()
        .resideInAnyPackage(root + ".domain..", root + ".application..", root + ".presentation..")
        .should()
        .dependOnClassesThat()
        .resideInAnyPackage(packages);
  }

  private static ArchRule independent(String module, String... forbidden) {
    String[] packages = new String[forbidden.length];
    for (int i = 0; i < forbidden.length; i++) {
      packages[i] = "com.blossom.ecomm." + forbidden[i] + "..";
    }
    return noClasses()
        .that()
        .resideInAPackage("com.blossom.ecomm." + module + "..")
        .should()
        .dependOnClassesThat()
        .resideInAnyPackage(packages);
  }

  /** Other modules may only use the public contracts: application.port.in and application.dto. */
  private static ArchRule hidden(String module) {
    String root = "com.blossom.ecomm." + module;
    return noClasses()
        .that()
        .resideOutsideOfPackage(root + "..")
        .should()
        .dependOnClassesThat()
        .resideInAnyPackage(
            root + ".domain..",
            root + ".application.usecase..",
            root + ".application.port.out..",
            root + ".infrastructure..",
            root + ".presentation..");
  }
}
