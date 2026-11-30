package software.daveturner.gametime;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.core.importer.Location;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchRule;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import software.daveturner.gametime.api.V1ApiDelegate;
import software.daveturner.gametime.service.GametimeService;
import software.daveturner.gametime.service.GametimeServiceImp;

@AnalyzeClasses(
    packagesOf = GametimeApplication.class,
    importOptions = ArchitectureRulesTest.AppMainClassesOnly.class)
class ArchitectureRulesTest {

  @ArchTest
  static final ArchRule simDoesNotDependOnTopLevelService =
      noClasses()
          .that()
          .resideInAPackage("software.daveturner.gametime.sim..")
          .should()
          .dependOnClassesThat()
          .belongToAnyOf(GametimeService.class, GametimeServiceImp.class)
          .because(
              "GametimeServiceImp depends on GameSimulator, so the reverse edge is a bean cycle; "
                  + "sim reads teams through TeamQueryService");

  @ArchTest
  static final ArchRule entitiesDoNotDependOnServicesOrSim =
      noClasses()
          .that()
          .resideInAPackage("software.daveturner.gametime.entity..")
          .should()
          .dependOnClassesThat()
          .resideInAnyPackage(
              "software.daveturner.gametime.service..", "software.daveturner.gametime.sim..")
          .because(
              "entities are persistence shapes; services and the engine depend on them, never the"
                  + " reverse");

  @ArchTest
  static final ArchRule generatedApiPackagesHoldOnlyTheDelegateAndAdvice =
      classes()
          .that()
          .resideInAnyPackage(
              "software.daveturner.gametime.api..", "software.daveturner.gametime.model..")
          .should()
          .implement(V1ApiDelegate.class)
          .orShould()
          .beAnnotatedWith(RestControllerAdvice.class)
          .because(
              "api and model are the generated packages; hand-written code there is limited to "
                  + "the delegate implementation and the API's exception handler");

  /** Imports gametime-app's main classes only: no tests, no generated gametime-api classes. */
  static final class AppMainClassesOnly implements ImportOption {
    private static final String APP_ROOT =
        GametimeApplication.class.getProtectionDomain().getCodeSource().getLocation().toString();

    @Override
    public boolean includes(Location location) {
      return location.asURI().toString().startsWith(APP_ROOT);
    }
  }
}
