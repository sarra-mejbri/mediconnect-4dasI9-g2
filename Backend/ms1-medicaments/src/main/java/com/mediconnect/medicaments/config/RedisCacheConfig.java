package com.mediconnect.medicaments.config;

import com.fasterxml.jackson.databind.JavaType;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.mediconnect.medicaments.entity.Medicament;
import com.mediconnect.medicaments.entity.Pharmacie;
import io.lettuce.core.ClientOptions;
import io.lettuce.core.SocketOptions;
import io.lettuce.core.TimeoutOptions;
import org.springframework.boot.autoconfigure.cache.RedisCacheManagerBuilderCustomizer;
import org.springframework.boot.autoconfigure.data.redis.LettuceClientConfigurationBuilderCustomizer;
import org.springframework.cache.annotation.CachingConfigurer;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.cache.interceptor.CacheErrorHandler;
import org.springframework.cache.interceptor.LoggingCacheErrorHandler;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.cache.RedisCacheConfiguration;
import org.springframework.data.redis.serializer.Jackson2JsonRedisSerializer;
import org.springframework.data.redis.serializer.RedisSerializationContext.SerializationPair;

import java.time.Duration;
import java.util.List;

/**
 * Cache Redis du catalogue (medicaments et pharmacies) : donnees tres lues et peu modifiees.
 * Les stocks et les reservations ne sont JAMAIS en cache : leur quantite doit etre exacte.
 * Redis est facultatif : s'il est arrete, MS1 lit directement MySQL.
 */
@Configuration
@EnableCaching
public class RedisCacheConfig implements CachingConfigurer {

    public static final String MEDICAMENT = "medicament";     // une fiche, cle = id
    public static final String MEDICAMENTS = "medicaments";   // la liste complete
    public static final String PHARMACIE = "pharmacie";
    public static final String PHARMACIES = "pharmacies";

    /** Duree de vie : meme si une suppression du cache echoue, la donnee est relue apres 10 minutes */
    private static final Duration DUREE = Duration.ofMinutes(10);

    private final ObjectMapper mapper = new ObjectMapper();

    /** Un format JSON par cache, avec son type exact : lisible dans redis-cli */
    @Bean
    public RedisCacheManagerBuilderCustomizer cachesDuCatalogue() {
        return builder -> builder
                .withCacheConfiguration(MEDICAMENT, json(mapper.constructType(Medicament.class)))
                .withCacheConfiguration(MEDICAMENTS, json(listeDe(Medicament.class)))
                .withCacheConfiguration(PHARMACIE, json(mapper.constructType(Pharmacie.class)))
                .withCacheConfiguration(PHARMACIES, json(listeDe(Pharmacie.class)))
                .enableStatistics(); // visible sur /actuator/metrics/cache.gets
    }

    private JavaType listeDe(Class<?> type) {
        return mapper.getTypeFactory().constructCollectionType(List.class, type);
    }

    private RedisCacheConfiguration json(JavaType type) {
        return RedisCacheConfiguration.defaultCacheConfig()
                .entryTtl(DUREE)
                .prefixCacheNameWith("ms1:") // cles : ms1:medicament::1
                .disableCachingNullValues()
                .serializeValuesWith(SerializationPair.fromSerializer(new Jackson2JsonRedisSerializer<>(mapper, type)));
    }

    /** Redis arrete : echec immediat au lieu de faire attendre l'utilisateur */
    @Bean
    public LettuceClientConfigurationBuilderCustomizer echecRapide() {
        return builder -> builder.clientOptions(ClientOptions.builder()
                .disconnectedBehavior(ClientOptions.DisconnectedBehavior.REJECT_COMMANDS)
                .socketOptions(SocketOptions.builder().connectTimeout(Duration.ofMillis(500)).build())
                .timeoutOptions(TimeoutOptions.enabled())
                .build());
    }

    /** Une erreur Redis est ecrite dans les logs, la requete continue avec MySQL */
    @Override
    public CacheErrorHandler errorHandler() {
        return new LoggingCacheErrorHandler();
    }
}
