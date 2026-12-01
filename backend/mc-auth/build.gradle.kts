plugins {
	java
	id("org.springframework.boot") version "3.2.5"
	id("io.spring.dependency-management") version "1.1.4"
	id("checkstyle")
}

group = "ru.skillbox.socialnetwork"
version = "0.0.1-SNAPSHOT"

java {
	toolchain {
		languageVersion = JavaLanguageVersion.of(21)
	}
}

extra["springCloudVersion"] = "2023.0.1"


dependencyManagement {
	imports {
		mavenBom("org.springframework.cloud:spring-cloud-dependencies:${property("springCloudVersion")}")
	}
}

repositories {
    mavenCentral()
    mavenLocal()
}

dependencies {
	implementation("org.springframework.boot:spring-boot-starter-data-jpa")
	implementation("org.springframework.boot:spring-boot-starter-validation")
	implementation("org.springframework.boot:spring-boot-starter-web")
    implementation("org.springframework.boot:spring-boot-starter-security")
	implementation("org.springframework.boot:spring-boot-starter-actuator")
	runtimeOnly("io.micrometer:micrometer-registry-prometheus")
	implementation("org.springframework.cloud:spring-cloud-starter-netflix-eureka-client")
	implementation("org.springframework.boot:spring-boot-starter-data-redis")
	implementation("org.liquibase:liquibase-core")
	implementation("org.springframework.kafka:spring-kafka")
    implementation("ru.skillbox.socialnetwork:mc-common-lib:1.1.3")
	implementation("io.jsonwebtoken:jjwt-api:0.12.3")
	runtimeOnly("io.jsonwebtoken:jjwt-impl:0.12.3")
	runtimeOnly("io.jsonwebtoken:jjwt-jackson:0.12.3")
	runtimeOnly("org.postgresql:postgresql")

	compileOnly("org.projectlombok:lombok")
	annotationProcessor("org.projectlombok:lombok")

	testImplementation("org.springframework.boot:spring-boot-starter-test")
	testImplementation("org.springframework.kafka:spring-kafka-test")
	testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}

tasks.withType<Test> {
	useJUnitPlatform()
}


checkstyle {
	toolVersion = "10.17.0"
	configFile = file("${project.rootDir}/config/checkstyle/checkstyle.xml")
	checkstyle.enableExternalDtdLoad.set(true)
}

tasks.checkstyleMain {
	source = fileTree("${project.rootDir}/src/main/java")
	include("**/*.java")
	exclude("**/resources/**")
	classpath = files()
}

tasks.checkstyleTest {
	source = fileTree("${project.rootDir}/src/test")
	include("**/*.java")
	classpath = files()
}