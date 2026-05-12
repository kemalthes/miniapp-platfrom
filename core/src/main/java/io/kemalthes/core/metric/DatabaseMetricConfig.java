package io.kemalthes.core.metric;


import io.micrometer.core.instrument.Gauge;
import io.micrometer.core.instrument.MeterRegistry;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Configuration;

@Configuration
@RequiredArgsConstructor
public class DatabaseMetricConfig {

//    private final MeterRegistry meterRegistry;
//    private final RealmRepository realmRepository;
//    private final MiniAppRepository miniAppRepository;
//    private final SessionRepository sessionRepository;
//
//    @PostConstruct
//    public void registerDatabaseGauges() {
//        Gauge.builder("realm_count", realmRepository,
//                        repo -> repo.countByStatus("ACTIVE"))
//                .description("Total number of active realms")
//                .register(meterRegistry);
//
//        Gauge.builder("published_miniapps_count", miniAppRepository,
//                        repo -> repo.countByStatus("PUBLISHED"))
//                .description("Total number of published mini-apps globally")
//                .register(meterRegistry);
//
//        Gauge.builder("active_sessions_count", sessionRepository,
//                        repo -> repo.countActiveSessions())
//                .description("Current number of active user sessions in miniapps")
//                .register(meterRegistry);
//    }
}
