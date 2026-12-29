// What players say about the server: the chat and /pomysl, kept for a week and listed every evening.
plugins {
    id("mcserver.paper-plugin")
}

dependencies {
    compileOnly(project(":core-api"))
    testImplementation(project(":core-api"))
}

tasks.runServer {
    pluginJars.from(project(":core").tasks.named("jar"))
    pluginJars.from(project(":hub").tasks.named("jar"))
}
