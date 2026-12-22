package ru.runa.wf.logic.bot.adminscript;

import org.dom4j.Document;
import org.dom4j.Element;
import ru.runa.wfe.commons.xml.XmlUtils;

/**
 * Parser for {@link ru.runa.wf.logic.bot.AdminScriptTaskHandler} settings
 * (schema defined in admin-script-task-handler.xsd).
 */
public class AdminScriptTaskHandlerXmlParser {

    private static final String SCRIPT_ELEMENT_NAME = "script";
    private static final String SCRIPT_NAME_ELEMENT_NAME = "scriptName";
    private static final String RESOURCES_ELEMENT_NAME = "resources";
    private static final String RESOURCE_ELEMENT_NAME = "resource";
    private static final String RESOURCE_NAME_ATTRIBUTE_NAME = "name";

    public static AdminScriptTaskHandlerSettings read(String configuration) {
        AdminScriptTaskHandlerSettings settings = new AdminScriptTaskHandlerSettings();
        Document document = XmlUtils.parseWithXSDValidation(configuration, "admin-script-task-handler.xsd");

        Element root = document.getRootElement();
        Element scriptElement = root.element(SCRIPT_ELEMENT_NAME);
        if (scriptElement != null) {
            settings.setScript(scriptElement.getText());
        }

        Element scriptNameElement = root.element(SCRIPT_NAME_ELEMENT_NAME);
        if (scriptNameElement != null) {
            settings.setScriptName(scriptNameElement.getTextTrim());
        }

        Element resourcesElement = root.element(RESOURCES_ELEMENT_NAME);
        if (resourcesElement != null) {
            for (Element resourceElement : resourcesElement.elements(RESOURCE_ELEMENT_NAME)) {
                String resourceName = resourceElement.attributeValue(RESOURCE_NAME_ATTRIBUTE_NAME);
                String resourceContent = resourceElement.getText();
                settings.addExternalResource(resourceName, resourceContent);
            }

        }

        return settings;
    }
}
