package app.superflow;

import java.util.Map;

/** Reconcile the independent campaign pointer with older and existing saves. */
final class CampaignProgress {
    static int highestVisited(Map<String, ?> values) {
        int highest = 1;
        for (String key : new String[]{"campaign", "level"}) {
            Object value = values.get(key);
            if (value instanceof Integer) {
                int level = (Integer) value;
                if (level >= 1 && level <= PlayRequest.MAX_CAMPAIGN_LEVEL) highest = Math.max(highest, level);
            }
        }
        for (int level = 1; level <= PlayRequest.MAX_CAMPAIGN_LEVEL; level++) {
            String slot = PlayRequest.campaign(level).key();
            if (Boolean.TRUE.equals(values.get("solved" + level)) || values.containsKey(slot)
                    || values.containsKey(slot + "/layout")) highest = Math.max(highest, level);
        }
        return highest;
    }

    static int nextLevel(Map<String, ?> values) {
        int highest = highestVisited(values);
        return highest < PlayRequest.MAX_CAMPAIGN_LEVEL && Boolean.TRUE.equals(values.get("solved" + highest))
                ? highest + 1 : highest;
    }
}
