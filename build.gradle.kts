// Un solo build para todos los plugins: cada módulo genera su propio .jar en <módulo>/build/libs/
subprojects {
    apply(plugin = "java")

    repositories {
        mavenCentral()
        maven("https://repo.papermc.io/repository/maven-public/")
        maven("https://repo.helpch.at/releases/")
        maven("https://jitpack.io")
    }

    dependencies {
        "compileOnly"("io.papermc.paper:paper-api:${property("paperVersion")}")
        "compileOnly"("me.clip:placeholderapi:2.11.6")
    }

    extensions.configure<JavaPluginExtension> {
        toolchain { languageVersion.set(JavaLanguageVersion.of(25)) }   // compila con JDK 25...
    }
    extensions.configure<SourceSetContainer>("sourceSets") {
        named("main") { java.srcDir(rootProject.file("common/src")) }   // código compartido (Text, Ranks…)
    }
    tasks.withType<JavaCompile> { options.encoding = "UTF-8"; options.release.set(property("javaVersion").toString().toInt()) }   // ...pero genera bytecode antiguo
    tasks.withType<Jar> { archiveFileName.set("${project.name}.jar") }
}
