package com.kemaless.core.ai.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;

@Getter
@ConfigurationProperties(prefix = "platform.ai")
public class PlatformAiProperties {

    private final Copilot copilot = new Copilot();

    private final Rag rag = new Rag();

    private final Media media = new Media();

    private final Validation validation = new Validation();

    private final Memory memory = new Memory();

    @Setter
    public static class Copilot {

        private Boolean enabled = false;

        public boolean isEnabled() {
            return enabled != null ? enabled : false;
        }
    }

    @Setter
    public static class Rag {

        private Boolean enabled = false;
        private Integer topK = 5;
        private Double similarityThreshold = 0.65;
        private Boolean bootstrapMiniappsOnStartup = true;

        public boolean isEnabled() {
            return enabled != null ? enabled : false;
        }

        public int getTopK() {
            return topK != null ? topK : 5;
        }

        public double getSimilarityThreshold() {
            return similarityThreshold != null ? similarityThreshold : 0.65;
        }

        public boolean isBootstrapMiniappsOnStartup() {
            return bootstrapMiniappsOnStartup != null ? bootstrapMiniappsOnStartup : true;
        }
    }

    public static class Media {

        @Setter
        private Boolean enabled = false;

        @Getter
        private final Minio minio = new Minio();

        public boolean isEnabled() {
            return enabled != null ? enabled : false;
        }

        @Setter
        public static class Minio {

            @Getter
            private String endpoint = "";

            @Getter
            private String publicBaseUrl = "";

            @Getter
            private String accessKey = "";

            @Getter
            private String secretKey = "";

            @Getter
            private String bucket = "";

            private Boolean bootstrapBucketOnStartup = true;

            public boolean isBootstrapBucketOnStartup() {
                return bootstrapBucketOnStartup != null ? bootstrapBucketOnStartup : true;
            }

            public boolean isComplete() {
                return endpoint != null && !endpoint.isBlank()
                        && accessKey != null && !accessKey.isBlank()
                        && secretKey != null && !secretKey.isBlank()
                        && bucket != null && !bucket.isBlank();
            }
        }
    }

    @Setter
    public static class Validation {

        private Boolean checkOnStartup = true;

        private Integer timeoutSeconds = 5;

        public boolean isNotCheckOnStartup() {
            return checkOnStartup != null && !checkOnStartup;
        }

        public int getTimeoutSeconds() {
            return timeoutSeconds != null ? timeoutSeconds : 5;
        }
    }

    @Setter
    public static class Memory {

        private Integer maxHistoryMessages = 20;

        public int getMaxHistoryMessages() {
            return maxHistoryMessages != null ? maxHistoryMessages : 20;
        }
    }
}