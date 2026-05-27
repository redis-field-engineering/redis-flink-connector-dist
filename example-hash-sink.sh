#!/bin/bash

./samples/gradlew -p ./samples :hash-sink:shadowJar

docker cp ./samples/jobs/hash-sink/build/libs/hash-sink-all-1.0-SNAPSHOT.jar jobmanager:/opt/flink/examples/streaming
docker exec -it jobmanager ./bin/flink run -d examples/streaming/hash-sink-all-1.0-SNAPSHOT.jar
