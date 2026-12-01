package dev.decoder.rejectr;

import dev.decoder.rejectr.repository.ShredRepository;
import dev.decoder.rejectr.service.StatsService;
import dev.decoder.rejectr.shred.Outcome;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.cache.CacheManager;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.cache.concurrent.ConcurrentMapCacheManager;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@SpringBootTest(classes = {StatsService.class, StatsCacheTest.TestCacheConfig.class})
class StatsCacheTest {

    @TestConfiguration
    @EnableCaching
    static class TestCacheConfig {
        @Bean
        @Primary
        CacheManager cacheManager() {
            return new ConcurrentMapCacheManager("weeklyStats");
        }
    }

    @Autowired
    private StatsService service;

    @Autowired
    private CacheManager cacheManager;

    @MockitoBean
    private ShredRepository repository;

    @Test
    void cachesResultUntilEvictedThenRecomputes() {
        when(repository.countByOutcomeLast7Days())
                .thenReturn(List.of())
                .thenReturn(List.of(row(Outcome.GHOSTED, 1)));

        assertEquals(List.of(), service.weekly());
        assertEquals(List.of(), service.weekly());
        verify(repository, times(1)).countByOutcomeLast7Days();

        cacheManager.getCache("weeklyStats").clear();

        List<?> recomputed = service.weekly();
        assertEquals(Outcome.values().length, recomputed.size());
        verify(repository, times(2)).countByOutcomeLast7Days();
    }

    private static ShredRepository.OutcomeCountProjection row(Outcome outcome, long total) {
        return new ShredRepository.OutcomeCountProjection() {
            @Override
            public String getOutcome() {
                return outcome.name();
            }

            @Override
            public long getTotal() {
                return total;
            }
        };
    }
}
