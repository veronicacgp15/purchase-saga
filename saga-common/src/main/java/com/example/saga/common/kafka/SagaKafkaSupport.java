package com.example.saga.common.kafka;

import com.example.saga.common.events.SagaEvent;
import com.example.saga.common.observability.kafka.SagaKafkaRecordInterceptor;
import org.apache.kafka.clients.consumer.ConsumerConfig;
import org.apache.kafka.clients.producer.ProducerConfig;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.apache.kafka.common.serialization.StringSerializer;
import org.springframework.kafka.config.ConcurrentKafkaListenerContainerFactory;
import org.springframework.kafka.core.ConsumerFactory;
import org.springframework.kafka.core.DefaultKafkaConsumerFactory;
import org.springframework.kafka.core.DefaultKafkaProducerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.core.ProducerFactory;
import org.springframework.kafka.support.serializer.JsonDeserializer;
import org.springframework.kafka.support.serializer.JsonSerializer;
import com.example.saga.common.observability.kafka.SagaKafkaProducerInterceptor;

import java.util.HashMap;
import java.util.Map;

public final class SagaKafkaSupport {

    public static final String TRUSTED_PACKAGES = "com.example.saga.common.*";

    private SagaKafkaSupport() {
    }

    public static Map<String, Object> producerProperties(String bootstrapServers) {
        Map<String, Object> props = new HashMap<>();
        props.put(ProducerConfig.BOOTSTRAP_SERVERS_CONFIG, bootstrapServers);
        props.put(ProducerConfig.KEY_SERIALIZER_CLASS_CONFIG, StringSerializer.class);
        props.put(ProducerConfig.VALUE_SERIALIZER_CLASS_CONFIG, JsonSerializer.class);
        props.put(ProducerConfig.INTERCEPTOR_CLASSES_CONFIG,
                SagaKafkaProducerInterceptor.class.getName());
        return props;
    }

    public static <V> ProducerFactory<String, V> producerFactory(String bootstrapServers) {
        return new DefaultKafkaProducerFactory<>(producerProperties(bootstrapServers));
    }

    public static <V> KafkaTemplate<String, V> kafkaTemplate(String bootstrapServers) {
        return new KafkaTemplate<>(producerFactory(bootstrapServers));
    }

    public static <T> Map<String, Object> consumerProperties(String bootstrapServers, Class<T> valueType) {
        Map<String, Object> props = new HashMap<>();
        props.put(ConsumerConfig.BOOTSTRAP_SERVERS_CONFIG, bootstrapServers);
        props.put(ConsumerConfig.KEY_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class);
        props.put(ConsumerConfig.VALUE_DESERIALIZER_CLASS_CONFIG, JsonDeserializer.class);
        props.put(JsonDeserializer.TRUSTED_PACKAGES, TRUSTED_PACKAGES);
        props.put(JsonDeserializer.VALUE_DEFAULT_TYPE, valueType.getName());
        props.put(JsonDeserializer.USE_TYPE_INFO_HEADERS, false);
        return props;
    }

    public static <T> ConsumerFactory<String, T> consumerFactory(String bootstrapServers, Class<T> valueType) {
        return new DefaultKafkaConsumerFactory<>(consumerProperties(bootstrapServers, valueType));
    }

    public static ConsumerFactory<String, SagaEvent> sagaEventConsumerFactory(String bootstrapServers) {
        return consumerFactory(bootstrapServers, SagaEvent.class);
    }

    public static <T> ConcurrentKafkaListenerContainerFactory<String, T> listenerFactory(
            ConsumerFactory<String, T> consumerFactory) {
        ConcurrentKafkaListenerContainerFactory<String, T> factory = new ConcurrentKafkaListenerContainerFactory<>();
        factory.setConsumerFactory(consumerFactory);
        factory.setRecordInterceptor(new SagaKafkaRecordInterceptor<>());
        return factory;
    }
}
