package com.fitness.aiservice.config;

import com.fitness.aiservice.model.Actvity;
import com.fitness.aiservice.repository.RecommendationRepository;
import com.fitness.aiservice.service.ActivityAiService;
import lombok.extern.slf4j.Slf4j;
import org.apache.kafka.common.TopicPartition;
import org.apache.kafka.common.serialization.ByteArraySerializer;
import org.apache.kafka.common.serialization.StringSerializer;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.kafka.KafkaProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.core.DefaultKafkaProducerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.core.ProducerFactory;
import org.springframework.kafka.listener.DeadLetterPublishingRecoverer;
import org.springframework.kafka.listener.DefaultErrorHandler;
import org.springframework.kafka.support.serializer.DelegatingByTypeSerializer;
import org.springframework.kafka.support.serializer.JsonSerializer;
import org.springframework.util.backoff.ExponentialBackOff;
import org.springframework.web.reactive.function.client.WebClientResponseException;

import java.util.Map;

/**
 * Failed activities are retried with growing pauses. When retries run out, the user gets a generic
 * recommendation and the original message goes to the dead-letter topic, from where it can be replayed.
 */
@Configuration
@Slf4j
public class KafkaErrorHandlingConfig {

    private static final String DEAD_LETTER_SUFFIX = ".DLT";
    private static final int MAX_RETRIES = 2;

    @Bean
    ProducerFactory<String, Object> deadLetterProducerFactory(KafkaProperties properties) {
        // Messages that could not be deserialized are forwarded as their original bytes.
        return new DefaultKafkaProducerFactory<>(
                properties.buildProducerProperties(null),
                new StringSerializer(),
                new DelegatingByTypeSerializer(Map.of(
                        byte[].class, new ByteArraySerializer(),
                        Actvity.class, new JsonSerializer<>())));
    }

    @Bean
    KafkaTemplate<String, Object> deadLetterTemplate(ProducerFactory<String, Object> deadLetterProducerFactory) {
        return new KafkaTemplate<>(deadLetterProducerFactory);
    }

    @Bean
    DefaultErrorHandler kafkaErrorHandler(
            KafkaTemplate<String, Object> deadLetterTemplate,
            ActivityAiService activityAiService,
            RecommendationRepository recommendationRepository,
            @Value("${kafka.retry.initial-interval:2000}") long initialInterval) {

        DeadLetterPublishingRecoverer deadLetters = new DeadLetterPublishingRecoverer(deadLetterTemplate,
                (message, ex) -> new TopicPartition(message.topic() + DEAD_LETTER_SUFFIX, -1));

        ExponentialBackOff backOff = new ExponentialBackOff(initialInterval, 2);
        backOff.setMaxAttempts(MAX_RETRIES);

        DefaultErrorHandler handler = new DefaultErrorHandler((message, ex) -> {
            log.error("Giving up on message {}-{}@{}", message.topic(), message.partition(), message.offset(), ex);
            if (message.value() instanceof Actvity activity) {
                recommendationRepository.save(activityAiService.createDefaultRecommendation(activity));
            }
            deadLetters.accept(message, ex);
        }, backOff);

        // A wrong key, URL or request body fails the same way every time. 429 and 5xx are retried.
        handler.addNotRetryableExceptions(
                WebClientResponseException.BadRequest.class,
                WebClientResponseException.Unauthorized.class,
                WebClientResponseException.Forbidden.class,
                WebClientResponseException.NotFound.class);
        return handler;
    }
}
