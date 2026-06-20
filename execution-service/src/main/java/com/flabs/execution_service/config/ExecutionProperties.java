package com.flabs.execution_service.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "execution")
public class ExecutionProperties {

    private Defaults defaults = new Defaults();
    private Ai ai = new Ai();
    private Workflow workflow = new Workflow();

    public Defaults getDefaults() {
        return defaults;
    }

    public void setDefaults(Defaults defaults) {
        this.defaults = defaults == null ? new Defaults() : defaults;
    }

    public Ai getAi() {
        return ai;
    }

    public void setAi(Ai ai) {
        this.ai = ai == null ? new Ai() : ai;
    }

    public Workflow getWorkflow() {
        return workflow;
    }

    public void setWorkflow(Workflow workflow) {
        this.workflow = workflow == null ? new Workflow() : workflow;
    }

    public static class Defaults {
        private String userId;
        private String sessionIdPrefix;

        public String getUserId() {
            return userId;
        }

        public void setUserId(String userId) {
            this.userId = userId;
        }

        public String getSessionIdPrefix() {
            return sessionIdPrefix;
        }

        public void setSessionIdPrefix(String sessionIdPrefix) {
            this.sessionIdPrefix = sessionIdPrefix;
        }
    }

    public static class Ai {
        private String defaultModel;
        private boolean requireApiKey = true;

        public String getDefaultModel() {
            return defaultModel;
        }

        public void setDefaultModel(String defaultModel) {
            this.defaultModel = defaultModel;
        }

        public boolean isRequireApiKey() {
            return requireApiKey;
        }

        public void setRequireApiKey(boolean requireApiKey) {
            this.requireApiKey = requireApiKey;
        }
    }

    public static class Workflow {
        private String outputKey;
        private String defaultOutput;
        private ForceRoute forceRoute = new ForceRoute();

        public String getOutputKey() {
            return outputKey;
        }

        public void setOutputKey(String outputKey) {
            this.outputKey = outputKey;
        }

        public String getDefaultOutput() {
            return defaultOutput;
        }

        public void setDefaultOutput(String defaultOutput) {
            this.defaultOutput = defaultOutput;
        }

        public ForceRoute getForceRoute() {
            return forceRoute;
        }

        public void setForceRoute(ForceRoute forceRoute) {
            this.forceRoute = forceRoute == null ? new ForceRoute() : forceRoute;
        }
    }

    public static class ForceRoute {
        private boolean enabled;
        private String key;
        private String value;

        public boolean isEnabled() {
            return enabled;
        }

        public void setEnabled(boolean enabled) {
            this.enabled = enabled;
        }

        public String getKey() {
            return key;
        }

        public void setKey(String key) {
            this.key = key;
        }

        public String getValue() {
            return value;
        }

        public void setValue(String value) {
            this.value = value;
        }
    }
}
