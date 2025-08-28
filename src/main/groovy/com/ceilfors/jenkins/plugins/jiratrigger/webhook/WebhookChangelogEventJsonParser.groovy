package com.ceilfors.jenkins.plugins.jiratrigger.webhook

import com.atlassian.jira.rest.client.api.domain.ChangelogGroup
import com.atlassian.jira.rest.client.api.domain.ChangelogItem
import com.atlassian.jira.rest.client.api.domain.Issue
import com.atlassian.jira.rest.client.internal.json.ChangelogItemJsonParser
import com.atlassian.jira.rest.client.internal.json.IssueJsonParser
import com.atlassian.jira.rest.client.internal.json.JsonObjectParser
import com.atlassian.jira.rest.client.internal.json.JsonParseUtil
import org.codehaus.jettison.json.JSONException
import org.codehaus.jettison.json.JSONObject

import static com.ceilfors.jenkins.plugins.jiratrigger.webhook.WebhookJsonParserUtils.satisfyRequiredKeys
import static com.ceilfors.jenkins.plugins.jiratrigger.webhook.util.WebhookJsonSanitizer.sanitizeKeys
/**
 * @author ceilfors
 */
class WebhookChangelogEventJsonParser implements JsonObjectParser<WebhookChangelogEvent> {

    /**
     * Not using ChangelogJsonParser because it is expecting "created" field which is not
     * being supplied from webhook event.
     */
    private final ChangelogItemJsonParser changelogItemJsonParser = new ChangelogItemJsonParser()
    private final IssueJsonParser issueJsonParser = new IssueJsonParser(new JSONObject([:]), new JSONObject([:]))

    @Override
    WebhookChangelogEvent parse(JSONObject webhookEvent) throws JSONException {
        satisfyRequiredKeys(webhookEvent)

        Collection<ChangelogItem> items = JsonParseUtil.parseJsonArray(
                webhookEvent.getJSONObject('changelog').getJSONArray('items'), changelogItemJsonParser)

        JSONObject issueJson = webhookEvent.getJSONObject('issue')

        sanitizeTimeTrackingFields(issueJson)

        Issue issue = issueJsonParser.parse(issueJson)
        new WebhookChangelogEvent(
                webhookEvent.getLong('timestamp'),
                webhookEvent.getString('webhookEvent'),
                issue,
                new ChangelogGroup(null, null, items)
        )
    }

    static void sanitizeTimeTrackingFields(JSONObject issueJson) {
        if (issueJson == null) {
            return
        }
        JSONObject timeTracking = issueJson.optJSONObject('fields')?.optJSONObject('timetracking')
        if (timeTracking == null) {
            return
        }

        Map<String, Class> fieldsToSanitize = [
                'originalEstimateSeconds' : Integer,
                'remainingEstimateSeconds': Integer,
                'timeSpentSeconds'       : Integer,
        ]

        sanitizeKeys(timeTracking, fieldsToSanitize, 0)
    }
}