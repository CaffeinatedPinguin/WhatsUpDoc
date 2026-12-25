package dev.whatsupdoc;

import static com.tngtech.archunit.core.domain.JavaClass.Predicates.resideInAnyPackage;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;
import static com.tngtech.archunit.library.modules.syntax.AllowedModuleDependencies.allow;
import static com.tngtech.archunit.library.modules.syntax.ModuleDependencyScope.consideringOnlyDependenciesBetweenModules;
import static com.tngtech.archunit.library.modules.syntax.ModuleRuleDefinition.modules;

import com.tngtech.archunit.base.DescribedPredicate;
import com.tngtech.archunit.core.domain.AccessTarget;
import com.tngtech.archunit.core.domain.JavaClass;
import com.tngtech.archunit.core.domain.JavaConstructor;
import com.tngtech.archunit.core.domain.JavaConstructorCall;
import com.tngtech.archunit.core.domain.JavaMethodCall;
import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchCondition;
import com.tngtech.archunit.lang.ArchRule;
import com.tngtech.archunit.lang.ConditionEvents;
import com.tngtech.archunit.lang.SimpleConditionEvent;
import com.tngtech.archunit.library.GeneralCodingRules;
import com.tngtech.archunit.library.modules.syntax.AllowedModuleDependencies;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** The structure of the backend: which module may use which, and what only one place may do. */
@AnalyzeClasses(packages = "dev.whatsupdoc", importOptions = ImportOption.DoNotIncludeTests.class)
class ArchitectureTest {

    private static final String ROOT = "dev.whatsupdoc";

    /** A new module or a new edge is a deliberate change to this map. */
    private static final Map<String, Set<String>> MODULES = Map.ofEntries(
            module("runtime"),
            module("settings"),
            module("security", "settings"),
            module("results", "settings"),
            module("checks", "settings", "results"),
            module("heartbeats", "settings", "results"),
            module("notifications", "settings", "results"),
            module("sync", "settings", "results"),
            module("status", "settings", "results", "heartbeats", "sync"));

    private static final DescribedPredicate<JavaClass> PUBLIC_MODULE_CLASSES = resideInAnyPackage("dev.whatsupdoc.*");

    private static final Set<String> WALL_CLOCK_TYPES = Set.of(
            "java.time.Instant",
            "java.time.LocalDate",
            "java.time.LocalDateTime",
            "java.time.ZonedDateTime",
            "java.time.OffsetDateTime",
            "java.time.LocalTime",
            "java.time.Year",
            "java.time.YearMonth");

    private static final Set<String> THREAD_METHODS = Set.of("ofVirtual", "ofPlatform", "startVirtualThread");

    private static final DescribedPredicate<JavaMethodCall> READS_THE_WALL_CLOCK =
            new DescribedPredicate<>("read the wall clock") {
                @Override
                public boolean test(JavaMethodCall call) {
                    AccessTarget.MethodCallTarget target = call.getTarget();
                    String owner = target.getOwner().getName();
                    boolean now = target.getName().equals("now")
                            && target.getRawParameterTypes().isEmpty()
                            && WALL_CLOCK_TYPES.contains(owner);
                    boolean ownClock =
                            owner.equals("java.time.Clock") && target.getName().startsWith("system");
                    return now || ownClock;
                }
            };

    private static final DescribedPredicate<JavaMethodCall> CREATES_THREADS =
            new DescribedPredicate<>("create threads or executors") {
                @Override
                public boolean test(JavaMethodCall call) {
                    AccessTarget.MethodCallTarget target = call.getTarget();
                    String owner = target.getOwner().getName();
                    boolean factory = owner.equals("java.lang.Thread") && THREAD_METHODS.contains(target.getName());
                    return owner.equals("java.util.concurrent.Executors") || factory;
                }
            };

    private static final DescribedPredicate<JavaConstructorCall> STARTS_A_THREAD =
            new DescribedPredicate<>("construct a thread") {
                @Override
                public boolean test(JavaConstructorCall call) {
                    return call.getTarget().getOwner().isAssignableTo(Thread.class);
                }
            };

    private static final ArchCondition<JavaClass> TAKE_DEPENDENCIES_FROM_A_LOMBOK_CONSTRUCTOR =
            new ArchCondition<>("take dependencies from a @RequiredArgsConstructor") {
                @Override
                public void check(JavaClass javaClass, ConditionEvents events) {
                    for (JavaConstructor constructor : javaClass.getConstructors()) {
                        boolean handWritten =
                                !constructor.getRawParameterTypes().isEmpty()
                                        && !constructor.isAnnotatedWith("lombok.Generated")
                                        && !hasQualifiedParameter(constructor);
                        if (handWritten) {
                            String message = constructor.getFullName() + " is hand-written";
                            events.add(SimpleConditionEvent.violated(javaClass, message));
                        }
                    }
                }
            };

    private static boolean hasQualifiedParameter(JavaConstructor constructor) {
        return constructor.getParameters().stream()
                .anyMatch(parameter ->
                        parameter.isAnnotatedWith("org.springframework.beans.factory.annotation.Qualifier"));
    }

    @ArchTest
    static final ArchRule beansUseLombokConstructors = classes()
            .that()
            .resideInAPackage(ROOT + "..")
            .and()
            .areMetaAnnotatedWith("org.springframework.stereotype.Component")
            .should(TAKE_DEPENDENCIES_FROM_A_LOMBOK_CONSTRUCTOR);

    /** Spring Data JDBC repositories and JdbcAggregateTemplate only. */
    @ArchTest
    static final ArchRule noNativeSql = noClasses()
            .should()
            .dependOnClassesThat()
            .resideInAPackage("org.springframework.jdbc.core..")
            .orShould()
            .dependOnClassesThat()
            .haveFullyQualifiedName("org.springframework.data.jdbc.repository.query.Query");

    @ArchTest
    static final ArchRule controllersDoNotReadHeaders = noClasses()
            .that()
            .areAnnotatedWith("org.springframework.web.bind.annotation.RestController")
            .should()
            .dependOnClassesThat()
            .haveFullyQualifiedName("org.springframework.web.bind.annotation.RequestHeader")
            .orShould()
            .dependOnClassesThat()
            .haveFullyQualifiedName("org.springframework.http.HttpHeaders");

    @ArchTest
    static final ArchRule noStandardStreams = GeneralCodingRules.NO_CLASSES_SHOULD_ACCESS_STANDARD_STREAMS;

    @ArchTest
    static final ArchRule noGenericExceptions = GeneralCodingRules.NO_CLASSES_SHOULD_THROW_GENERIC_EXCEPTIONS;

    @ArchTest
    static final ArchRule noJavaUtilLogging = GeneralCodingRules.NO_CLASSES_SHOULD_USE_JAVA_UTIL_LOGGING;

    @ArchTest
    static final ArchRule noFieldInjection = GeneralCodingRules.NO_CLASSES_SHOULD_USE_FIELD_INJECTION;

    @ArchTest
    static final ArchRule noDeprecatedApi = GeneralCodingRules.DEPRECATED_API_SHOULD_NOT_BE_USED;

    @ArchTest
    static final ArchRule modulesUseOnlyTheirAllowedDependencies = modules()
            .definedByPackages(ROOT + ".(*)..")
            .should()
            .respectTheirAllowedDependencies(allowed(), consideringOnlyDependenciesBetweenModules())
            .andShould()
            .onlyDependOnEachOtherThroughClassesThat(PUBLIC_MODULE_CLASSES)
            .andShould()
            .beFreeOfCycles();

    @ArchTest
    static final ArchRule everyModuleIsDeclared = classes()
            .that()
            .resideInAPackage(ROOT + "..")
            .and()
            .resideOutsideOfPackage(ROOT)
            .should()
            .resideInAnyPackage(declaredPackages());

    @ArchTest
    static final ArchRule onlyTheRuntimeModuleReadsTheWallClock = noClasses()
            .that()
            .resideOutsideOfPackage("dev.whatsupdoc.runtime")
            .should()
            .callMethodWhere(READS_THE_WALL_CLOCK);

    @ArchTest
    static final ArchRule onlyTheRuntimeModuleCreatesThreads = noClasses()
            .that()
            .resideOutsideOfPackage("dev.whatsupdoc.runtime")
            .should()
            .callMethodWhere(CREATES_THREADS)
            .orShould()
            .callConstructorWhere(STARTS_A_THREAD)
            .orShould()
            .dependOnClassesThat()
            .haveSimpleName("SimpleAsyncTaskExecutor");

    @ArchTest
    static final ArchRule controllersLiveInAWebSubpackage = classes()
            .that()
            .areAnnotatedWith("org.springframework.web.bind.annotation.RestController")
            .should()
            .resideInAPackage("dev.whatsupdoc.*.web");

    /** One implementation needs no interface; the notification channel is the one port. */
    @ArchTest
    static final ArchRule interfacesAreOnlyPortsAndRepositories = classes()
            .that()
            .areInterfaces()
            .and()
            .resideInAPackage(ROOT + "..")
            .should()
            .haveSimpleNameEndingWith("Repository")
            .orShould()
            .haveFullyQualifiedName("dev.whatsupdoc.notifications.NotificationChannel");

    private static Map.Entry<String, Set<String>> module(String name, String... dependencies) {
        return Map.entry(name, Set.of(dependencies));
    }

    private static AllowedModuleDependencies allowed() {
        List<Map.Entry<String, Set<String>>> entries = List.copyOf(MODULES.entrySet());
        Map.Entry<String, Set<String>> first = entries.getFirst();
        String[] firstTargets = first.getValue().toArray(String[]::new);
        AllowedModuleDependencies result = allow().fromModule(first.getKey()).toModules(firstTargets);
        for (Map.Entry<String, Set<String>> entry : entries.subList(1, entries.size())) {
            String[] targets = entry.getValue().toArray(String[]::new);
            result = result.fromModule(entry.getKey()).toModules(targets);
        }
        return result;
    }

    private static String[] declaredPackages() {
        return MODULES.keySet().stream().map(name -> ROOT + "." + name + "..").toArray(String[]::new);
    }
}
