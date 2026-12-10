import org.springframework.boot.gradle.tasks.run.BootRun

plugins {
	kotlin("jvm") version "2.4.21"
	kotlin("plugin.spring") version "2.4.21"
	id("org.springframework.boot") version "4.2.0"
	id("io.spring.dependency-management") version "1.1.7"
	jacoco
	id("info.solidsoft.pitest") version "1.19.0"
}

group = "dev.rogerbertan"
version = "0.0.1-SNAPSHOT"

java {
	toolchain {
		languageVersion = JavaLanguageVersion.of(25)
	}
}

repositories {
	mavenCentral()
}

dependencies {
	implementation("org.springframework.boot:spring-boot-starter-actuator")
	implementation("org.springframework.boot:spring-boot-starter-data-mongodb")
	implementation("org.springframework.boot:spring-boot-starter-validation")
	implementation("org.springframework.boot:spring-boot-starter-webmvc")
	implementation("org.jetbrains.kotlin:kotlin-reflect")
	implementation("tools.jackson.module:jackson-module-kotlin")
	developmentOnly("org.springframework.boot:spring-boot-devtools")
	developmentOnly("org.springframework.boot:spring-boot-docker-compose")
	testImplementation("org.springframework.boot:spring-boot-starter-actuator-test")
	testImplementation("org.springframework.boot:spring-boot-starter-data-mongodb-test")
	testImplementation("org.springframework.boot:spring-boot-starter-validation-test")
	testImplementation("org.springframework.boot:spring-boot-starter-webmvc-test")
	testImplementation("org.springframework.boot:spring-boot-testcontainers")
	testImplementation("org.jetbrains.kotlin:kotlin-test-junit5")
	testImplementation("org.testcontainers:testcontainers-junit-jupiter")
	testImplementation("org.testcontainers:testcontainers-mongodb")
	testImplementation("io.mockk:mockk-jvm:1.14.13")
	testImplementation("io.rest-assured:rest-assured:7.0.0")
	testImplementation("io.rest-assured:kotlin-extensions:7.0.0")
	testImplementation("io.rest-assured:json-path-gpath:7.0.0")
	testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}

kotlin {
	compilerOptions {
		freeCompilerArgs.addAll("-Xjsr305=strict", "-Xemit-jvm-type-annotations")
	}
}

tasks.withType<Test> {
	useJUnitPlatform()
	finalizedBy(tasks.jacocoTestReport)
}

val coverageExclusions = listOf(
	"dev/rogerbertan/shapeless_shop/ShapelessShopApplication*",
)

tasks.withType<JacocoReportBase> {
	classDirectories.setFrom(
		files(classDirectories.files.map { fileTree(it) { exclude(coverageExclusions) } })
	)
}

tasks.jacocoTestCoverageVerification {
	violationRules {
		rule {
			limit {
				counter = "LINE"
				minimum = "0.80".toBigDecimal()
			}
			limit {
				counter = "BRANCH"
				minimum = "0.80".toBigDecimal()
			}
		}
	}
}

tasks.check {
	dependsOn(tasks.jacocoTestCoverageVerification)
}

pitest {
	pitestVersion = "1.30.2"
	junit5PluginVersion = "1.2.3"
	targetClasses = listOf("dev.rogerbertan.shapeless_shop.*")
	excludedClasses = listOf("dev.rogerbertan.shapeless_shop.ShapelessShopApplication*")
	excludedMethods = listOf("get*")
	mutators = listOf(
		"CONDITIONALS_BOUNDARY",
		"INCREMENTS",
		"INVERT_NEGS",
		"MATH",
		"NEGATE_CONDITIONALS",
		"EMPTY_RETURNS",
		"FALSE_RETURNS",
		"TRUE_RETURNS",
		"NULL_RETURNS",
		"PRIMITIVE_RETURNS",
	)
	threads = 4
	outputFormats = listOf("HTML", "XML")
	timestampedReports = false
	mutationThreshold = 80
}

tasks.named<BootRun>("bootRun") {
	systemProperty("spring.profiles.active", findProperty("profile") ?: "dev")
}
