# Merging classloader

This project, when the Quarkus command `Hello` is executed, adds a new classloader to fetch the resources
from the GAV `dev.snowdrop:model:1.0.0-SNAPSHOT`, merge it with the Quarkus classloader, create a `Message` object using the class from the model
jar and customize the messages according to the languages using too the `messages_xx.properties` files.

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
  -Dquarkus.args="--jar-path=$JAR_MODEL -l fr quarkus" -Dsuspend
```