plugins { java }
java { toolchain { languageVersion.set(JavaLanguageVersion.of(25)) } }
// -PlabJars=<目录>：GuizhanLibPlugin.jar、authlib-6.0.58.jar
// -PcandidateDir=<目录>：待测的 Netheopoiesis-tiangong.jar、Wildernether-tiangong.jar、MiaoSkyCore.jar；-Pbaseline 用的旧版放在其下 baseline/
val labJars = file(providers.gradleProperty("labJars").orNull ?: error("缺少 -PlabJars=<依赖目录>，见 README"))
val candidate = file(providers.gradleProperty("candidateDir").orNull ?: error("缺少 -PcandidateDir=<候选目录>，见 README"))
repositories {
    mavenLocal { content { includeVersion("com.github.SlimefunGuguProject", "Slimefun4", "331a7f5-tiangong-20261204") } }
    mavenCentral()
    maven("https://repo.papermc.io/repository/maven-public/")
}
dependencies {
    implementation(files("$candidate/Netheopoiesis-tiangong.jar", "$candidate/Wildernether-tiangong.jar", "$candidate/MiaoSkyCore.jar"))
    implementation(files("$labJars/GuizhanLibPlugin.jar"))
    implementation("com.github.SlimefunGuguProject:Slimefun4:331a7f5-tiangong-20261204")
    implementation("io.papermc.paper:paper-api:1.21.11-R0.1-SNAPSHOT")
    testImplementation(platform("org.junit:junit-bom:6.1.3"))
    testImplementation("org.junit.jupiter:junit-jupiter")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
    testImplementation(files("$labJars/authlib-6.0.58.jar"))
    testImplementation("org.mockbukkit.mockbukkit:mockbukkit-v1.21:4.116.3")
}
tasks.withType<JavaCompile>().configureEach { options.encoding="UTF-8"; options.release=21 }
tasks.test {
    useJUnitPlatform()
    if (providers.gradleProperty("baseline").isPresent) {
        // Compile against the additive candidate API; load old production implementations first
        // only for the selected pre-existing behavior regressions.
        classpath = files("$candidate/baseline/Netheopoiesis-tiangong.jar", "$candidate/baseline/Wildernether-tiangong.jar") + classpath
    }
}
