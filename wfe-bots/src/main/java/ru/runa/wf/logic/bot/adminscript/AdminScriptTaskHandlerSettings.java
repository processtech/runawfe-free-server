package ru.runa.wf.logic.bot.adminscript;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import ru.runa.wf.logic.bot.AdminScriptTaskHandler;

/**
 * Settings for {@link AdminScriptTaskHandler}.
 */
public class AdminScriptTaskHandlerSettings {

    private String script;

    private String scriptName;

    private final Map<String, String> externalResources = new LinkedHashMap<>();

    public String getScript() {
        return script;
    }

    public void setScript(String script) {
        this.script = script;
    }

    public String getScriptName() {
        return scriptName;
    }

    public void setScriptName(String scriptName) {
        this.scriptName = scriptName;
    }

    public Map<String, String> getExternalResources() {
        return Collections.unmodifiableMap(externalResources);
    }

    public void addExternalResource(String key, String value) {
        this.externalResources.put(key, value);
    }
}
