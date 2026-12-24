package app.superflow;

import java.time.LocalDate;
import java.util.HashMap;
import java.util.Map;
import java.util.Arrays;

public class ResumeCheck {
    public static void main(String[] args) {
        Map<String, Object> values = new HashMap<>();
        assert CampaignProgress.nextLevel(values) == 1;
        values.put("level", -1); // Last opened Daily in 1.1.
        values.put("solved1", true);
        values.put("solved2", true);
        assert CampaignProgress.nextLevel(values) == 3;
        values.put("campaign", 2); // Already-regressed 1.2 pointer.
        values.put(PlayRequest.campaign(7).key(), "saved paths");
        assert CampaignProgress.nextLevel(values) == 7;
        values.put("campaign", CampaignProgress.highestVisited(values));
        values.put("level", 1); // Replay a solved earlier level.
        assert CampaignProgress.nextLevel(values) == 7;
        values.put("solved7", true);
        assert CampaignProgress.nextLevel(values) == 8;
        values.put("level", 0); // Last opened Custom.
        assert CampaignProgress.nextLevel(values) == 8;
        values.put("solved60", true);
        assert CampaignProgress.nextLevel(values) == 60;
        values.clear();
        values.put("level", 61);
        values.put("campaign", -1);
        assert CampaignProgress.nextLevel(values) == 1;
        values.put("level", 19); // Legacy last-level pointer without save or solved flag.
        assert CampaignProgress.nextLevel(values) == 19;
        values.put(PlayRequest.campaign(20).key() + "/layout", "cached layout");
        assert CampaignProgress.nextLevel(values) == 20;

        LocalDate date = LocalDate.of(2026, 12, 23);
        PlayRequest menuDate = PlayRequest.daily(date);
        PlayRequest tappedNextDay = PlayRequest.daily(date.plusDays(1));
        assert tappedNextDay.seed == menuDate.seed + 1;
        assert !tappedNextDay.key().equals(menuDate.key());
        // The saved request represents the puzzle clicked, even if the clock advances.
        assert Arrays.equals(tappedNextDay.state(), PlayRequest.fromState(tappedNextDay.state()).state());
        PlayRequest[] requests = {PlayRequest.campaign(3), PlayRequest.campaign(60),
                PlayRequest.daily(date), new PlayRequest(0, 10, 8, 2, 355199904)};
        for (PlayRequest pendingFromNextOrMenu : requests) {
            PlayRequest restored = PlayRequest.fromState(pendingFromNextOrMenu.state());
            assert restored != null;
            assert restored.key().equals(pendingFromNextOrMenu.key());
            assert Arrays.equals(restored.state(), pendingFromNextOrMenu.state());
        }
        assert PlayRequest.fromState(null) == null;
        assert PlayRequest.fromState(new long[]{0, 11, 8, 2, 55}) == null;
        System.out.println("Resume checks passed");
    }
}
