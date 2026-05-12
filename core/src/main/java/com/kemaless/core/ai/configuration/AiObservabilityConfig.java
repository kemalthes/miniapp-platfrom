package com.kemaless.core.ai.configuration;//package com.techokratos.springai.configuration;
//
//import io.micrometer.core.instrument.MeterRegistry;
//import io.micrometer.core.instrument.Timer;
//import org.springframework.ai.chat.model.ChatResponse;
//import org.springframework.context.annotation.Bean;
//import org.springframework.context.annotation.Configuration;
//
//import java.util.function.Consumer;
//
//@Configuration
//public class AiObservabilityConfig {
//
//    @Bean
//    public Consumer<ChatResponse> aiMetricsCallback(MeterRegistry meterRegistry) {
//        Timer timer = Timer.builder("ai.response.processing")
//                .description("Время обработки AI-ответа приложением")
//                .register(meterRegistry);
//
//        return response -> {
//            if (response.getMetadata() != null && response.getMetadata().getUsage() != null) {
//                var usage = response.getMetadata().getUsage();
//               meterRegistry.counter("ai.tokens.prompt.custom",
//                        "model", "gpt-4o-mini").increment(usage.getPromptTokens());
//                meterRegistry.counter("ai.tokens.completion.custom",
//                        "model", "gpt-4o-mini").increment(usage.getCompletionTokens());
//            }
//        };
//    }
//}