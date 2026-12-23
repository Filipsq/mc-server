// "Łowcy Okazów": shoot animals with sleeping arrows, keep them in a pen, earn coins every second.
plugins {
    id("mcserver.paper-plugin")
}

dependencies {
    compileOnly(project(":core-api"))
    testImplementation(project(":core-api"))
}

tasks.runServer {
    // The game runs on the hub server for now, so start the whole set together.
    pluginJars.from(project(":core").tasks.named("jar"))
    pluginJars.from(project(":hub").tasks.named("jar"))
}

tasks.test {
    // PackModelsTest reads the resource pack, so a change in it has to run the tests again.
    inputs
        .dir(rootProject.layout.projectDirectory.dir("resourcepack/pack"))
        .withPropertyName("resourcePack")
        .withPathSensitivity(PathSensitivity.RELATIVE)
}
