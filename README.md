# Merging classloader


```bash
export JAR_MODEL=$HOME/.m2/repository/dev/snowdrop/model/1.0.0-SNAPSHOT/model-1.0.0-SNAPSHOT.jar 
set JAR_MODEL $HOME/.m2/repository/dev/snowdrop/model/1.0.0-SNAPSHOT/model-1.0.0-SNAPSHOT.jar

java -jar ./cli/target/cli-1.0.0-SNAPSHOT-runner.jar \
  --jar-path=$JAR_MODEL \
  -l en \
  quarkus
```

To debug
```bash
set JAR_MODEL $HOME/.m2/repository/dev/snowdrop/model/1.0.0-SNAPSHOT/model-1.0.0-SNAPSHOT.jar
mvn compile -pl cli quarkus:dev \
  -Dquarkus.args="--jar-path=$JAR_MODEL -l fr quarkus"
```