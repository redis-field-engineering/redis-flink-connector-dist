#!/bin/bash

./samples/gradlew -p ./samples :json-sink:shadowJar

docker cp ./samples/jobs/json-sink/build/libs/json-sink-all-1.0-SNAPSHOT.jar jobmanager:/opt/flink/examples/streaming
docker exec -it jobmanager ./bin/flink run -d examples/streaming/json-sink-all-1.0-SNAPSHOT.jar
