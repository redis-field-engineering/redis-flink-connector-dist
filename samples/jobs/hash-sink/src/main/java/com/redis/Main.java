package com.redis;

import com.redis.flink.sink.RedisHashObjectSerializer;
import com.redis.flink.sink.RedisHashSinkBuilder;
import com.redis.flink.sink.RedisHashSinkConfig;
import org.apache.flink.streaming.api.environment.StreamExecutionEnvironment;

import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class Main {
    public static void main(String[] args) throws Exception {
        Map<String, String> params = parseArgs(args);

        String host = params.getOrDefault("redis.host", System.getenv().getOrDefault("REDIS_HOST", "localhost"));
        int port = Integer.parseInt(params.getOrDefault("redis.port", System.getenv().getOrDefault("REDIS_PORT", "6379")));
        String password = params.getOrDefault("redis.password", System.getenv("REDIS_PASSWORD"));
        long ttlSeconds = Long.parseLong(params.getOrDefault("redis.ttl-seconds", "300"));
        String keyPrefix = params.getOrDefault("redis.key-prefix", "hash-sink:order:");

        RedisHashSinkConfig sinkConfig = RedisHashSinkConfig.builder()
                .host(host)
                .port(port)
                .password(password == null ? "" : password)
                .ttlSeconds(ttlSeconds)
                .flushOnCheckpoint(false)
                .build();

        RedisHashSinkBuilder<DemoOrder> sinkBuilder = new RedisHashSinkBuilder<DemoOrder>(
                new RedisHashObjectSerializer<>(),
                sinkConfig
        ).keyExtractor(order -> keyPrefix + order.getId());

        List<DemoOrder> orders = Arrays.asList(
                new DemoOrder("1001", "cust-1", System.currentTimeMillis(), 3, "CREATED"),
                new DemoOrder("1002", "cust-2", System.currentTimeMillis(), 1, "PAID"),
                new DemoOrder("1003", "cust-3", System.currentTimeMillis(), 5, "SHIPPED")
        );

        StreamExecutionEnvironment env = StreamExecutionEnvironment.getExecutionEnvironment();
        env.fromCollection(orders).sinkTo(sinkBuilder.build());
        env.execute("Hash Sink Sample");
    }

    private static Map<String, String> parseArgs(String[] args) {
        Map<String, String> parsed = new HashMap<>();
        for (int i = 0; i < args.length - 1; i += 2) {
            String key = args[i];
            if (key.startsWith("--")) {
                parsed.put(key.substring(2), args[i + 1]);
            }
        }
        return parsed;
    }
}
