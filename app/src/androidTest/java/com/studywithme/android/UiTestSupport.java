package com.studywithme.android;

import static org.junit.Assert.assertTrue;

import androidx.annotation.NonNull;
import androidx.navigation.NavController;
import androidx.navigation.fragment.NavHostFragment;
import androidx.recyclerview.widget.RecyclerView;
import androidx.test.core.app.ActivityScenario;
import androidx.test.platform.app.InstrumentationRegistry;

import com.google.android.material.bottomnavigation.BottomNavigationView;

import java.net.HttpURLConnection;
import java.net.URL;

/**
 * Shared synchronization and navigation helpers for API 36/37-safe instrumented UI tests.
 */
final class UiTestSupport {

    interface Condition {
        boolean check();
    }

    private UiTestSupport() {
    }

    static boolean isBackendReachable() {
        try {
            HttpURLConnection conn = (HttpURLConnection) new URL(
                    BuildConfig.API_BASE_URL + "api/public/banners"
            ).openConnection();
            conn.setConnectTimeout(2000);
            conn.setReadTimeout(2000);
            conn.setRequestMethod("GET");
            int code = conn.getResponseCode();
            conn.disconnect();
            return code == 200;
        } catch (Exception e) {
            return false;
        }
    }

    static void selectTabAndWait(@NonNull ActivityScenario<MainActivity> scenario, int tabId) {
        scenario.onActivity(activity -> {
            BottomNavigationView bottomNav = activity.findViewById(R.id.bottom_navigation);
            bottomNav.setSelectedItemId(tabId);
        });
        waitForDestination(scenario, tabId);
    }

    static void waitForDestination(@NonNull ActivityScenario<MainActivity> scenario, int expectedDestId) {
        waitUntil(6000L, () -> {
            int[] current = new int[]{-1};
            scenario.onActivity(a -> {
                NavHostFragment navHost = (NavHostFragment) a.getSupportFragmentManager()
                        .findFragmentById(R.id.nav_host_fragment);
                if (navHost != null) {
                    NavController nc = navHost.getNavController();
                    if (nc.getCurrentDestination() != null) {
                        current[0] = nc.getCurrentDestination().getId();
                    }
                }
            });
            return current[0] == expectedDestId;
        });
    }

    static int getAdapterCount(@NonNull ActivityScenario<MainActivity> scenario, int recyclerViewId) {
        int[] count = new int[]{-1};
        scenario.onActivity(a -> {
            RecyclerView rv = a.findViewById(recyclerViewId);
            count[0] = (rv != null && rv.getAdapter() != null) ? rv.getAdapter().getItemCount() : -1;
        });
        return count[0];
    }

    static void waitForAdapterCount(
            @NonNull ActivityScenario<MainActivity> scenario,
            int recyclerViewId,
            int expected
    ) {
        waitUntil(3000L, () -> getAdapterCount(scenario, recyclerViewId) == expected);
    }

    static void waitForAdapterAtLeast(
            @NonNull ActivityScenario<MainActivity> scenario,
            int recyclerViewId,
            int minCount
    ) {
        waitUntil(3000L, () -> getAdapterCount(scenario, recyclerViewId) >= minCount);
    }

    static void waitUntil(long timeoutMs, @NonNull Condition condition) {
        long deadline = System.currentTimeMillis() + timeoutMs;
        while (System.currentTimeMillis() < deadline) {
            InstrumentationRegistry.getInstrumentation().waitForIdleSync();
            if (condition.check()) {
                return;
            }
            try {
                Thread.sleep(60L);
            } catch (InterruptedException ignored) {
            }
        }
        InstrumentationRegistry.getInstrumentation().waitForIdleSync();
        assertTrue("Condition timed out after " + timeoutMs + "ms", condition.check());
    }
}
