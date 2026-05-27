package com.redis;

import com.redis.flink.RedisMessage;
import com.redis.flink.Util;
import com.redis.flink.sink.RedisSinkConfig;
import com.redis.flink.sink.RedisPassthroughSerializer;
import com.redis.flink.sink.RedisSinkBuilder;
import com.redis.flink.source.partitioned.RedisSourceBuilder;
import com.redis.flink.source.partitioned.RedisSourceConfig;
import com.redis.flink.source.partitioned.reader.deserializer.RedisMessageDeserializer;
import io.opentelemetry.api.GlobalOpenTelemetry;
import io.opentelemetry.api.trace.*;
import io.opentelemetry.context.Context;
import org.apache.flink.api.common.eventtime.WatermarkStrategy;
import org.apache.flink.api.common.functions.MapFunction;
import org.apache.flink.api.common.typeinfo.TypeInformation;
import org.apache.flink.configuration.Configuration;
import org.apache.flink.streaming.api.environment.StreamExecutionEnvironment;
import org.slf4j.Logger;
import redis.clients.jedis.JedisPooled;

import java.util.Optional;

public class Main {
    private static Tracer tracer = GlobalOpenTelemetry.getTracer("flink-taskmanager");

    public static void main(String[] args) throws Exception {
        Configuration globalConfig = new Configuration();
        System.out.println("Setting global config");
        globalConfig.setString("redis.host", "redis");
        String sourceTopic = System.getenv("REDIS_SOURCE_TOPIC") != null ? System.getenv("REDIS_SOURCE_TOPIC") : "test";
        String sinkTopic = System.getenv("REDIS_SINK_TOPIC") != null ? System.getenv("REDIS_SINK_TOPIC") : "output";


        RedisSinkConfig sinkConfig = RedisSinkConfig.builder()
                .host("redis")
                .topicName(sinkTopic)
                .numPartitions(4)
                .otelServiceName("flink-taskmanager")
                .build();

        RedisSourceConfig sourceConfig = RedisSourceConfig.builder()
                .host("redis")
                .port(6379)
                .consumerGroup("test-group")
                .topicName(sourceTopic)
                .startFromLastAcknowledgedMessage(true)
                .numPartitions(4)
                .otelServiceName("flink-taskmanager")
                .build();


        RedisSourceBuilder<RedisMessage> sourceBuilder = new RedisSourceBuilder<>(sourceConfig, new RedisMessageDeserializer());
        RedisSinkBuilder<RedisMessage> sinkBuilder = new RedisSinkBuilder<>(new RedisPassthroughSerializer(), sinkConfig);
        final StreamExecutionEnvironment env = StreamExecutionEnvironment.getExecutionEnvironment();
        env.getConfig().setGlobalJobParameters(globalConfig);
        env.enableCheckpointing(5000);
        env.setParallelism(4);
        TypeInformation<RedisMessage> typeInfo = TypeInformation.of(RedisMessage.class);
        String sourceName = "Redis to Redis";
        env.fromSource(sourceBuilder.build(), WatermarkStrategy.noWatermarks(), sourceName, typeInfo).map(new SpanBearingMappingClass("first")).map(new SpanBearingMappingClass("second")).sinkTo(sinkBuilder.build());

        env.execute(sourceName);
    }

    public static class SpanBearingMappingClass implements MapFunction<RedisMessage, RedisMessage> {
        private static Logger logger = org.slf4j.LoggerFactory.getLogger(SpanBearingMappingClass.class);
        private final String name;

        public SpanBearingMappingClass(String name){
            this.name = name;
        }

        @Override
        public RedisMessage map(RedisMessage redisMessage) throws Exception {
            String traceId = redisMessage.getTraceId();
            String parentSpanId = redisMessage.getSpanId();
            Span span = getSpanFromParentAndTrace(parentSpanId, traceId, String.format("processing:%s", name));

            try{
                return redisMessage;
            } finally {
                span.end();
            }

        }
    }

    public static Span getSpanFromParentAndTrace(String parentSpanId, String traceId, String spanName){
        SpanContext spanContext = SpanContext.createFromRemoteParent(
                traceId,
                parentSpanId,
                TraceFlags.getSampled(),
                TraceState.getDefault()
        );
        return tracer.spanBuilder(spanName).setParent(Context.current().with(Span.wrap(spanContext))).startSpan();
    }
}
