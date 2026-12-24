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
        assert CampaignProgress.nextLevel(values) == 61;
        values.clear();
        values.put("level", PlayRequest.MAX_CAMPAIGN_LEVEL + 1);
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
        // All v1.2.2 legacy campaign definitions and save keys are unchanged.
        for (int level = 1; level <= 60; level++) {
            int width = 5 + (level - 1) / 10;
            int mode = (level - 1) % 10 / 4;
            assert PlayRequest.campaign(level).key().equals("v2/" + level + "/" + width
                    + "/" + (width - mode) + "/" + mode + "/" + level);
        }
        int number = 61;
        for (int mode = 3; mode <= 4; mode++) {
            for (int width = 8; width <= 10; width++) {
                for (int colors = width - 2; colors <= width; colors++) {
                    assert PlayRequest.advancedLevel(width, colors, mode) == number;
                    PlayRequest request = PlayRequest.campaign(number++);
                    assert request.width == width && request.colors == colors && request.mode == mode;
                    assert PlayRequest.fromState(request.state()).key().equals(request.key());
                    PlayRequest custom = PlayRequest.custom(width, colors, mode, 99);
                    assert custom.mode == mode;
                    assert PlayRequest.fromState(custom.state()).mode == mode;
                }
            }
        }
        assert number == PlayRequest.MAX_CAMPAIGN_LEVEL + 1;
        values.clear();
        values.put("level", 1);
        values.put(PlayRequest.campaign(69).key() + "/layout", "cached expert layout");
        assert CampaignProgress.nextLevel(values) == 69;
        values.put("solved69", true);
        assert CampaignProgress.nextLevel(values) == 70;
        values.put("solved78", true);
        assert CampaignProgress.nextLevel(values) == 78;
        assert PlayRequest.maxMode(7) == PlayRequest.HARD;
        assert PlayRequest.maxMode(8) == PlayRequest.MASTER;
        assert PlayRequest.coerceMode(7, PlayRequest.EXPERT) == PlayRequest.HARD;
        assert PlayRequest.coerceMode(7, PlayRequest.MASTER) == PlayRequest.HARD;
        assert PlayRequest.custom(7, 9, PlayRequest.MASTER, 99).mode == PlayRequest.HARD;
        assert PlayRequest.custom(7, 9, PlayRequest.MASTER, 99).colors == 7;
        assert PlayRequest.fromState(new long[]{0, 7, 6, 4, 99}) == null;
        assert PlayRequest.daily(date).mode == PlayRequest.HARD;

        assert PlayRequest.fromState(null) == null;
        assert PlayRequest.fromState(new long[]{0, 11, 8, 2, 55}) == null;
        System.out.println("Resume checks passed");
    }
}
