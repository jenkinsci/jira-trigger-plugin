package com.ceilfors.jenkins.plugins.jiratrigger.webhook.util

import org.codehaus.jettison.json.JSONObject
import org.slf4j.Logger
import org.slf4j.LoggerFactory

/**
 * Utility class for sanitizing JSON fields in webhook payloads.
 * Primarily used to coerce values into expected types and apply fallback defaults
 * when parsing fails or values are malformed.
 *
 * This is especially useful for fields like time tracking estimates in JIRA webhook events.
 */
final class WebhookJsonSanitizer {

    private static final Logger LOG = LoggerFactory.getLogger(WebhookJsonSanitizer)

    /**
     * Private constructor to prevent instantiation of this utility class.
     */
    private WebhookJsonSanitizer() {
        // Utility class; do not instantiate
    }

    /**
     * Sanitizes the values of specified keys in a given {@link JSONObject} by coercing them
     * to their expected types. If coercion fails, the fallback value is applied.
     *
     * @param jsonObject     The JSON object containing the fields to sanitize.
     * @param expectedTypes  A map of field names to their expected types (e.g., Integer.class).
     * @param fallbackValue  The value to use when parsing fails (default is {@code 0}).
     */
    static void sanitizeKeys(JSONObject jsonObject, Map<String, Class<?>> expectedTypes, Object fallbackValue = 0) {
        if (jsonObject == null) {
            return
        }

        expectedTypes.each { String key, Class<?> expectedType ->
            if (jsonObject.has(key)) {
                Object value = jsonObject.opt(key)
                Object parsedValue = tryParse(value, expectedType)

                jsonObject.put(key, parsedValue != null ? parsedValue : fallbackValue)

                if (parsedValue == null) {
                    LOG.warn("Failed to parse key '{}' with value '{}' to type '{}'",
                            key, value, expectedType.simpleName)
                }
            }
        }
    }

    /**
     * Attempts to coerce a value into the specified type.
     * Supports basic types: Integer, Long, Double, Boolean, and String.
     *
     * @param value         The value to parse.
     * @param expectedType  The target type to coerce into.
     * @return              The parsed value if successful; {@code null} otherwise.
     */
    static Object tryParse(Object value, Class<?> expectedType) {
        try {
            if (expectedType.isInstance(value)) {
                return value
            }

            if (value && value.getClass() == String) {
                String stringValue = (String) value
                switch (expectedType) {
                    case Integer:
                        return stringValue.isInteger() ? Integer.parseInt(stringValue) : null
                    case Long:
                        return stringValue.isLong() ? Long.parseLong(stringValue) : null
                    case Double:
                        return stringValue.isDouble() ? Double.parseDouble(stringValue) : null
                    case Boolean:
                        return ['true', 'false'].contains(stringValue.toLowerCase()) ?
                                Boolean.parseBoolean(stringValue) : null
                    case String:
                        return stringValue
                    default:
                        return null
                }
            }
        } catch (IllegalArgumentException  e) {
            LOG.debug("Exception while parsing value '{}': {}", value, e.message)
        }
        null
    }
}
