package ru.runa.wf.logic.bot;

import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import ru.runa.wf.logic.bot.adminscript.AdminScriptTaskHandlerSettings;
import ru.runa.wf.logic.bot.adminscript.AdminScriptTaskHandlerXmlParser;
import ru.runa.wfe.commons.ftl.ExpressionEvaluator;
import ru.runa.wfe.extension.handler.TaskHandlerBase;
import ru.runa.wfe.service.ScriptingService;
import ru.runa.wfe.service.delegate.Delegates;
import ru.runa.wfe.task.dto.WfTask;
import ru.runa.wfe.user.User;
import ru.runa.wfe.var.VariableProvider;
import ru.runa.wfe.var.file.FileVariable;

/**
 * Task handler for executing an admin script from a business process.
 */
public class AdminScriptTaskHandler extends TaskHandlerBase {

    private static final String CONFIGURED_NOT_MESSAGE = "AdminScriptTaskHandler is not configured";
    private AdminScriptTaskHandlerSettings settings;

    @Override
    public void setConfiguration(String configuration) throws Exception {
        settings = AdminScriptTaskHandlerXmlParser.read(configuration);
    }

    @Override
    public Map<String, Object> handle(User user, VariableProvider variableProvider, WfTask task) throws Exception {
        if (settings == null) {
            throw new IllegalStateException(CONFIGURED_NOT_MESSAGE);
        }
        ScriptingService scriptingService = Delegates.getScriptingService();
        String scriptText = resolveScriptText(scriptingService);
        scriptText = ExpressionEvaluator.substitute(scriptText, variableProvider);

        Map<String, byte[]> externalResources = new HashMap<>();
        for (Map.Entry<String, String> entry : settings.getExternalResources().entrySet()) {
            externalResources.put(entry.getKey(), resolveResourceBytes(entry.getValue(), variableProvider));
        }
        scriptingService.executeAdminScript(user, scriptText.getBytes(StandardCharsets.UTF_8), externalResources);

        return Collections.emptyMap();
    }

    private String resolveScriptText(ScriptingService scriptingService) {
        if (settings.getScript() != null) {
            return settings.getScript();
        }

        byte[] scriptBytes = scriptingService.getScriptSource(settings.getScriptName());
        if (scriptBytes == null || scriptBytes.length == 0) {
            throw new IllegalArgumentException("Admin script '" + settings.getScriptName() + "' is empty or not found");
        }
        return new String(scriptBytes, StandardCharsets.UTF_8);
    }

    private byte[] resolveResourceBytes(String content, VariableProvider variableProvider) {
        if (content == null) {
            return new byte[0];
        }
        String trimContent = content.trim();
        if (trimContent.startsWith("${") && trimContent.endsWith("}")) {
            Object value = ExpressionEvaluator.evaluateVariable(variableProvider, trimContent);
            if (value instanceof FileVariable) {
                byte[] data = ((FileVariable) value).getData();
                if (data == null || data.length == 0) {
                    data = new byte[0];
                }
                return data;
            }
        }
        String substitutedContent = ExpressionEvaluator.substitute(content, variableProvider);
        return substitutedContent.getBytes(StandardCharsets.UTF_8);
    }
}
