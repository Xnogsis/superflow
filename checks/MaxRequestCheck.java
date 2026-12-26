package app.superflow;

import java.util.*;

/** Mode 5 is custom-only, isolated from legacy keys and state. */
public final class MaxRequestCheck {
    public static void main(String[] args) {
        int bins = 0;
        for (int n = 5; n <= 10; n++) {
            boolean any = false;
            for (int p = 3; p <= n; p++) {
                boolean supported = PlayRequest.sparseSupported(n, p, PlayRequest.MAX);
                any |= supported;
                if (supported) bins++;
                long[] state = {0, n, p, 5, 123456789};
                PlayRequest parsed = PlayRequest.fromState(state);
                assert (parsed != null) == supported;
                if (supported) {
                    assert parsed.key().equals("v2/0/" + n + "/" + p + "/5/123456789");
                    assert Arrays.equals(parsed.state(), state);
                }
                state[0] = 1;
                assert PlayRequest.fromState(state) == null;
                state[0] = -1;
                assert PlayRequest.fromState(state) == null;
            }
            assert PlayRequest.customMaxMode(n) == (any ? PlayRequest.MAX : PlayRequest.maxMode(n));
            for (int p = 2; p <= 11; p++) {
                PlayRequest r = PlayRequest.custom(n, p, PlayRequest.MAX, 42);
                assert r.mode == PlayRequest.customMaxMode(n);
                if (any) assert PlayRequest.sparseSupported(n, r.colors, PlayRequest.MAX);
                assert Arrays.equals(PlayRequest.fromState(r.state()).state(), r.state());
            }
        }
        assert bins > 0;
        assert PlayRequest.maxMode(8) == PlayRequest.MASTER;
        assert PlayRequest.custom(8, 8, PlayRequest.MASTER, 99).key().equals("v2/0/8/8/4/99");
        String encoded = "";
        for (int i = 0; i < 12; i++) encoded = RecentMax.remember(encoded, "geometry" + i);
        List<String> history = RecentMax.decode(encoded);
        assert history.size() == RecentMax.LIMIT && history.get(0).equals("geometry11");
        assert !history.contains("geometry3") && RecentMax.rank(history, "geometry3") == RecentMax.LIMIT;
        assert RecentMax.rank(history, "geometry4") > RecentMax.rank(history, "geometry11");
        history = RecentMax.decode(RecentMax.remember(encoded, "geometry4"));
        assert history.size() == RecentMax.LIMIT && history.get(0).equals("geometry4");
        assert Collections.frequency(history, "geometry4") == 1;
        assert RecentMax.decode("").isEmpty();
        System.out.println("Max request and recent geometry checks passed: " + bins + " bins");
    }
}
