package com.studywithme.android;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import android.content.Context;
import android.view.View;
import android.widget.EditText;
import android.widget.TextView;

import androidx.navigation.NavController;
import androidx.navigation.fragment.NavHostFragment;
import androidx.recyclerview.widget.RecyclerView;
import androidx.test.ext.junit.rules.ActivityScenarioRule;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;

import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.android.material.textfield.TextInputLayout;
import com.studywithme.android.core.network.ApiResponse;
import com.studywithme.android.core.storage.TokenManager;
import com.studywithme.android.di.NetworkModule;
import com.studywithme.android.feature.auth.data.AuthRepository;

import org.junit.Assume;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

import java.net.HttpURLConnection;
import java.net.URL;
import java.util.Map;

import retrofit2.Response;

/**
 * End-to-end functional verification across all implemented screens, filters, navigation gates,
 * and live Spring Boot backend Auth + Public API contracts.
 */
@RunWith(AndroidJUnit4.class)
public class FullFeatureE2ETest {

    @Rule
    public ActivityScenarioRule<MainActivity> activityRule =
            new ActivityScenarioRule<>(MainActivity.class);

    private Context appContext;
    private TokenManager tokenManager;

    @Before
    public void setUp() {
        appContext = InstrumentationRegistry.getInstrumentation().getTargetContext();
        tokenManager = NetworkModule.provideTokenManager(appContext);
    }

    @Test
    public void homeScreen_liveBackendSyncAndNavigationActions() {
        Assume.assumeTrue("Backend http://10.0.2.2:8080/ is not reachable", isBackendReachable());

        // Wait for live banner + categories + tutors from Spring Boot PublicApiController
        waitUntil(8000L, () -> {
            String[] texts = new String[2];
            int[] count = new int[]{0};
            activityRule.getScenario().onActivity(a -> {
                TextView badge = a.findViewById(R.id.tvHeroBadge);
                TextView cat1 = a.findViewById(R.id.tvCat1Title);
                RecyclerView rv = a.findViewById(R.id.rvFeaturedTutors);
                texts[0] = badge != null ? badge.getText().toString() : "";
                texts[1] = cat1 != null ? cat1.getText().toString() : "";
                count[0] = (rv != null && rv.getAdapter() != null) ? rv.getAdapter().getItemCount() : 0;
            });
            return texts[0].contains("THPT") && texts[1].contains("Cấp 1") && count[0] >= 3;
        });

        // Header notifications -> NotificationFragment -> back
        activityRule.getScenario().onActivity(a -> a.findViewById(R.id.btnHeaderNotifications).performClick());
        waitForDestination(R.id.notificationFragment);
        activityRule.getScenario().onActivity(a -> {
            assertEquals(View.VISIBLE, a.findViewById(R.id.toolbar).getVisibility());
            assertEquals(View.GONE, a.findViewById(R.id.bottom_navigation).getVisibility());
            a.onSupportNavigateUp();
        });
        waitForDestination(R.id.homeFragment);

        // Hero CTA -> Booking1k1Fragment -> back
        activityRule.getScenario().onActivity(a -> a.findViewById(R.id.btnHeroCta).performClick());
        waitForDestination(R.id.booking1k1Fragment);
        activityRule.getScenario().onActivity(MainActivity::onSupportNavigateUp);
        waitForDestination(R.id.homeFragment);

        // Header search icon -> TutorListFragment; Header profile icon -> ProfileFragment
        activityRule.getScenario().onActivity(a -> a.findViewById(R.id.btnHeaderSearch).performClick());
        waitForDestination(R.id.tutorListFragment);
        activityRule.getScenario().onActivity(a -> a.findViewById(R.id.btnHeaderProfile).performClick());
        waitForDestination(R.id.profileFragment);
    }

    @Test
    public void tutorSearch_allFourSortsCustomPriceRangeAndResetWork() {
        selectTabAndWait(R.id.tutorListFragment);
        waitForAdapterCount(R.id.rvTutors, 4);

        // Subject filter: Toán
        activityRule.getScenario().onActivity(a -> a.findViewById(R.id.chipSubMath).performClick());
        waitUntil(2000L, () -> getAdapterCount(R.id.rvTutors) > 0 && getAdapterCount(R.id.rvTutors) < 4);
        activityRule.getScenario().onActivity(a -> {
            assertEquals(View.VISIBLE, a.findViewById(R.id.viewFilterActiveDot).getVisibility());
            a.findViewById(R.id.chipSubAll).performClick();
        });
        waitForAdapterCount(R.id.rvTutors, 4);

        // Sort: Rating Desc -> Rating Asc -> Price Asc -> Price Desc -> Toggle Off
        activityRule.getScenario().onActivity(a -> a.findViewById(R.id.chipSortRatingDesc).performClick());
        waitUntil(2000L, () -> firstTutorName().contains("Trần Hoàng")); // 5.0 highest rating

        activityRule.getScenario().onActivity(a -> a.findViewById(R.id.chipSortRatingAsc).performClick());
        waitUntil(2000L, () -> firstTutorName().contains("Minh Quân")); // 4.92 lowest rating

        activityRule.getScenario().onActivity(a -> a.findViewById(R.id.chipSortPriceAsc).performClick());
        waitUntil(2000L, () -> firstTutorName().contains("Thu Hà")); // 150k lowest price

        activityRule.getScenario().onActivity(a -> a.findViewById(R.id.chipSortPriceDesc).performClick());
        waitUntil(2000L, () -> firstTutorName().contains("Trần Hoàng")); // 180k highest price

        // Toggle off active sort
        activityRule.getScenario().onActivity(a -> a.findViewById(R.id.chipSortPriceDesc).performClick());
        InstrumentationRegistry.getInstrumentation().waitForIdleSync();
        activityRule.getScenario().onActivity(a ->
                assertEquals(View.GONE, a.findViewById(R.id.viewFilterActiveDot).getVisibility())
        );

        // Expand custom price range card
        activityRule.getScenario().onActivity(a -> {
            assertEquals(View.GONE, a.findViewById(R.id.cardPriceRange).getVisibility());
            a.findViewById(R.id.btnTutorFilterToggle).performClick();
            assertEquals(View.VISIBLE, a.findViewById(R.id.cardPriceRange).getVisibility());
        });

        // Normal price range: 150000..170000 -> 3 tutors (150k, 160k, 170k)
        activityRule.getScenario().onActivity(a -> {
            ((EditText) a.findViewById(R.id.etPriceMin)).setText("150000");
            ((EditText) a.findViewById(R.id.etPriceMax)).setText("170000");
        });
        waitForAdapterCount(R.id.rvTutors, 3);

        // Inverted price range: 170000..150000 -> auto-normalized to 150000..170000 -> still 3 tutors!
        activityRule.getScenario().onActivity(a -> {
            ((EditText) a.findViewById(R.id.etPriceMin)).setText("170000");
            ((EditText) a.findViewById(R.id.etPriceMax)).setText("150000");
        });
        waitForAdapterCount(R.id.rvTutors, 3);

        // Out of range: 900000..999000 -> empty state + reset button restores 4 tutors
        activityRule.getScenario().onActivity(a -> {
            ((EditText) a.findViewById(R.id.etPriceMin)).setText("900000");
            ((EditText) a.findViewById(R.id.etPriceMax)).setText("999000");
        });
        waitForAdapterCount(R.id.rvTutors, 0);
        activityRule.getScenario().onActivity(a -> {
            assertEquals(View.VISIBLE, a.findViewById(R.id.layoutTutorSearchEmpty).getVisibility());
            a.findViewById(R.id.btnTutorResetFilters).performClick();
        });
        waitForAdapterCount(R.id.rvTutors, 4);
        activityRule.getScenario().onActivity(a -> {
            assertEquals("", ((EditText) a.findViewById(R.id.etPriceMin)).getText().toString());
            assertEquals("", ((EditText) a.findViewById(R.id.etPriceMax)).getText().toString());
            assertEquals(View.GONE, a.findViewById(R.id.layoutTutorSearchEmpty).getVisibility());
        });
    }

    @Test
    public void coursesAndMessages_tabsFiltersMarkReadAndNavigationWork() {
        // Tab 3: Courses
        selectTabAndWait(R.id.courseListFragment);
        activityRule.getScenario().onActivity(a -> {
            assertEquals(View.VISIBLE, a.findViewById(R.id.layoutActiveClasses).getVisibility());
            a.findViewById(R.id.tabUpcomingClasses).performClick();
            assertTrue(((TextView) a.findViewById(R.id.tvEmptyClassTitle)).getText().toString().contains("sắp diễn ra"));
            a.findViewById(R.id.tabCompletedClasses).performClick();
            assertTrue(((TextView) a.findViewById(R.id.tvEmptyClassTitle)).getText().toString().contains("hoàn thành"));
            a.findViewById(R.id.tabActiveClasses).performClick();
            a.findViewById(R.id.btnJoinStudyRoom).performClick();
        });
        waitForDestination(R.id.courseDetailFragment);
        activityRule.getScenario().onActivity(MainActivity::onSupportNavigateUp);
        waitForDestination(R.id.courseListFragment);

        // Quick chat button from Courses switches to Messages tab
        activityRule.getScenario().onActivity(a -> a.findViewById(R.id.btnClassChatTutor).performClick());
        waitForDestination(R.id.conversationListFragment);
        waitForAdapterCount(R.id.rvConversations, 4);

        // Search in Messages
        activityRule.getScenario().onActivity(a ->
                ((EditText) a.findViewById(R.id.etChatSearch)).setText("StudyWithMe")
        );
        waitForAdapterCount(R.id.rvConversations, 1);
        activityRule.getScenario().onActivity(a -> a.findViewById(R.id.btnChatClearSearch).performClick());
        waitForAdapterCount(R.id.rvConversations, 4);

        // Mark all read hides button and removes unread counter from chip
        activityRule.getScenario().onActivity(a -> {
            assertEquals(View.VISIBLE, a.findViewById(R.id.btnMarkAllRead).getVisibility());
            a.findViewById(R.id.btnMarkAllRead).performClick();
            assertEquals(View.GONE, a.findViewById(R.id.btnMarkAllRead).getVisibility());
            assertEquals("Tất cả", ((TextView) a.findViewById(R.id.chipChatAll)).getText().toString());
        });

        // Open ChatRoom via StudyBot button -> navigate back
        activityRule.getScenario().onActivity(a -> a.findViewById(R.id.btnAskStudyBot).performClick());
        waitForDestination(R.id.chatRoomFragment);
        activityRule.getScenario().onActivity(MainActivity::onSupportNavigateUp);
        waitForDestination(R.id.conversationListFragment);
    }

    @Test
    public void authFullLifecycle_liveRegisterCheckEmailLoginMeGates401AndLogout() throws Exception {
        Assume.assumeTrue("Backend http://10.0.2.2:8080/ is not reachable", isBackendReachable());

        tokenManager.clearSession();
        String uniqueEmail = "e2e" + (System.currentTimeMillis() % 1_000_000_000L) + "@swm.vn";
        String fullName = "Học Viên E2E Android";

        // 1. Guest Profile state & Login Gate check
        selectTabAndWait(R.id.profileFragment);
        activityRule.getScenario().onActivity(a -> {
            assertEquals("Khách StudyWithMe", ((TextView) a.findViewById(R.id.tvProfileName)).getText().toString());
            assertEquals("Đăng nhập / Đăng ký", ((TextView) a.findViewById(R.id.tvLogoutLabel)).getText().toString());
            assertEquals(View.GONE, a.findViewById(R.id.ivProfileVerified).getVisibility());
            // Tapping Edit Profile as guest must redirect to LoginFragment
            a.findViewById(R.id.rowEditProfile).performClick();
        });
        waitForDestination(R.id.loginFragment);

        // 2. Client-side Login validation
        activityRule.getScenario().onActivity(a -> {
            ((EditText) a.findViewById(R.id.etLoginEmail)).setText("bad-email");
            ((EditText) a.findViewById(R.id.etLoginPassword)).setText("123456");
            a.findViewById(R.id.btnLoginSubmit).performClick();
            assertEquals(View.VISIBLE, a.findViewById(R.id.loginErrorBanner).getVisibility());
            assertTrue(((TextView) a.findViewById(R.id.errorBannerText)).getText().toString().contains("định dạng"));
            a.findViewById(R.id.btnGoToRegister).performClick();
        });
        waitForDestination(R.id.registerFragment);

        // 3. Client-side Register validation (mismatched confirm password)
        activityRule.getScenario().onActivity(a -> {
            ((EditText) a.findViewById(R.id.etRegFullName)).setText(fullName);
            ((EditText) a.findViewById(R.id.etRegEmail)).setText(uniqueEmail);
            ((EditText) a.findViewById(R.id.etRegPhone)).setText("0912345678");
            ((EditText) a.findViewById(R.id.etRegPassword)).setText("Test@1234");
            ((EditText) a.findViewById(R.id.etRegConfirmPassword)).setText("KhacNhau1");
            a.findViewById(R.id.btnRegisterSubmit).performClick();
            assertEquals(View.VISIBLE, a.findViewById(R.id.registerErrorBanner).getVisibility());
            assertTrue(((TextView) a.findViewById(R.id.errorBannerText)).getText().toString().contains("không khớp"));
        });

        // 4. Live POST /api/auth/dang-ky -> auto-navigates to LoginFragment with prefilled email
        activityRule.getScenario().onActivity(a -> {
            ((EditText) a.findViewById(R.id.etRegConfirmPassword)).setText("Test@1234");
            a.findViewById(R.id.btnRegisterSubmit).performClick();
        });
        waitForDestination(R.id.loginFragment);
        activityRule.getScenario().onActivity(a ->
                assertEquals(uniqueEmail, ((EditText) a.findViewById(R.id.etLoginEmail)).getText().toString())
        );

        // 5. Live GET /api/auth/check-email on blur + duplicate registration backend error
        activityRule.getScenario().onActivity(a -> a.findViewById(R.id.btnGoToRegister).performClick());
        waitForDestination(R.id.registerFragment);
        activityRule.getScenario().onActivity(a -> {
            EditText regEmail = a.findViewById(R.id.etRegEmail);
            EditText regPhone = a.findViewById(R.id.etRegPhone);
            regEmail.requestFocus();
            regEmail.setText(uniqueEmail);
            regPhone.requestFocus(); // triggers onFocusChange(false) -> checkEmailAvailability
        });
        waitUntil(5000L, () -> {
            CharSequence[] err = new CharSequence[1];
            activityRule.getScenario().onActivity(a -> {
                TextInputLayout til = a.findViewById(R.id.tilRegEmail);
                err[0] = til != null ? til.getError() : null;
            });
            return err[0] != null && err[0].toString().contains("đã được đăng ký");
        });

        // Duplicate register submit -> shows backend 400 error banner
        activityRule.getScenario().onActivity(a -> {
            ((EditText) a.findViewById(R.id.etRegFullName)).setText(fullName);
            ((EditText) a.findViewById(R.id.etRegPhone)).setText("0912345678");
            ((EditText) a.findViewById(R.id.etRegPassword)).setText("Test@1234");
            ((EditText) a.findViewById(R.id.etRegConfirmPassword)).setText("Test@1234");
            a.findViewById(R.id.btnRegisterSubmit).performClick();
        });
        waitUntil(5000L, () -> {
            boolean[] shown = new boolean[]{false};
            activityRule.getScenario().onActivity(a -> {
                View banner = a.findViewById(R.id.registerErrorBanner);
                shown[0] = banner != null && banner.getVisibility() == View.VISIBLE;
            });
            return shown[0];
        });

        // 6. Live POST /api/auth/dang-nhap with wrong password -> 401 error banner
        activityRule.getScenario().onActivity(a -> a.findViewById(R.id.btnBackToLogin).performClick());
        waitForDestination(R.id.loginFragment);
        activityRule.getScenario().onActivity(a -> {
            ((EditText) a.findViewById(R.id.etLoginEmail)).setText(uniqueEmail);
            ((EditText) a.findViewById(R.id.etLoginPassword)).setText("WrongPass1");
            a.findViewById(R.id.btnLoginSubmit).performClick();
        });
        waitUntil(5000L, () -> {
            String[] errText = new String[]{""};
            activityRule.getScenario().onActivity(a -> {
                View banner = a.findViewById(R.id.loginErrorBanner);
                TextView tv = a.findViewById(R.id.errorBannerText);
                if (banner != null && banner.getVisibility() == View.VISIBLE && tv != null) {
                    errText[0] = tv.getText().toString();
                }
            });
            return errText[0].contains("không chính xác");
        });
        assertFalse(tokenManager.isLoggedIn());

        // 7. Live POST /api/auth/dang-nhap with valid credentials -> JWT saved -> navigates Home
        activityRule.getScenario().onActivity(a -> {
            ((EditText) a.findViewById(R.id.etLoginPassword)).setText("Test@1234");
            a.findViewById(R.id.btnLoginSubmit).performClick();
        });
        waitForDestination(R.id.homeFragment);
        assertTrue(tokenManager.isLoggedIn());
        assertEquals(fullName, tokenManager.getFullName());
        assertEquals(uniqueEmail, tokenManager.getEmail());

        // 8. Live GET /api/auth/me with AuthInterceptor Bearer JWT
        AuthRepository repo = new AuthRepository(appContext);
        Response<ApiResponse<Map<String, Object>>> meResp = repo.getCurrentUser().execute();
        assertTrue("Expected HTTP 200 on /api/auth/me", meResp.isSuccessful());
        assertNotNull(meResp.body());
        assertTrue(meResp.body().isSuccess());
        assertEquals(uniqueEmail, String.valueOf(meResp.body().getData().get("email")));

        // 9. Logged-in Profile UI + Authenticated Navigation Gates
        selectTabAndWait(R.id.profileFragment);
        activityRule.getScenario().onActivity(a -> {
            assertEquals(fullName, ((TextView) a.findViewById(R.id.tvProfileName)).getText().toString());
            assertEquals(uniqueEmail + " •", ((TextView) a.findViewById(R.id.tvProfileContact)).getText().toString());
            assertEquals(View.VISIBLE, a.findViewById(R.id.ivProfileVerified).getVisibility());
            assertEquals("Đăng xuất tài khoản", ((TextView) a.findViewById(R.id.tvLogoutLabel)).getText().toString());
            a.findViewById(R.id.rowEditProfile).performClick();
        });
        waitForDestination(R.id.editProfileFragment);
        activityRule.getScenario().onActivity(MainActivity::onSupportNavigateUp);
        waitForDestination(R.id.profileFragment);

        activityRule.getScenario().onActivity(a -> a.findViewById(R.id.rowChangePassword).performClick());
        waitForDestination(R.id.changePasswordFragment);
        activityRule.getScenario().onActivity(MainActivity::onSupportNavigateUp);
        waitForDestination(R.id.profileFragment);

        // 10. Logout clears session and navigates to LoginFragment
        activityRule.getScenario().onActivity(a -> a.findViewById(R.id.btnLogout).performClick());
        waitForDestination(R.id.loginFragment);
        assertFalse(tokenManager.isLoggedIn());
        assertNull(tokenManager.getAccessToken());

        // 11. AuthInterceptor auto-clears stale/tampered token on HTTP 401
        tokenManager.saveFullSession("tampered.invalid.jwt", "999", uniqueEmail, fullName, "ROLE_HOC_VIEN");
        assertTrue(tokenManager.isLoggedIn());
        Response<ApiResponse<Map<String, Object>>> unauthResp = repo.getCurrentUser().execute();
        assertEquals(401, unauthResp.code());
        assertFalse("AuthInterceptor must clear session on 401", tokenManager.isLoggedIn());
    }

    private boolean isBackendReachable() {
        try {
            HttpURLConnection conn = (HttpURLConnection) new URL(BuildConfig.API_BASE_URL + "api/public/banners").openConnection();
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

    private void selectTabAndWait(int tabId) {
        activityRule.getScenario().onActivity(activity -> {
            BottomNavigationView bottomNav = activity.findViewById(R.id.bottom_navigation);
            bottomNav.setSelectedItemId(tabId);
        });
        waitForDestination(tabId);
    }

    private void waitForDestination(int expectedDestId) {
        waitUntil(6000L, () -> {
            int[] current = new int[]{-1};
            activityRule.getScenario().onActivity(a -> {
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

    private int getAdapterCount(int recyclerViewId) {
        int[] count = new int[]{-1};
        activityRule.getScenario().onActivity(a -> {
            RecyclerView rv = a.findViewById(recyclerViewId);
            count[0] = (rv != null && rv.getAdapter() != null) ? rv.getAdapter().getItemCount() : -1;
        });
        return count[0];
    }

    private void waitForAdapterCount(int recyclerViewId, int expected) {
        waitUntil(3000L, () -> getAdapterCount(recyclerViewId) == expected);
    }

    private String firstTutorName() {
        String[] name = new String[]{""};
        activityRule.getScenario().onActivity(a -> {
            RecyclerView rv = a.findViewById(R.id.rvTutors);
            if (rv != null) {
                RecyclerView.ViewHolder vh = rv.findViewHolderForAdapterPosition(0);
                if (vh != null) {
                    TextView tv = vh.itemView.findViewById(R.id.tvName);
                    if (tv != null) {
                        name[0] = tv.getText().toString();
                    }
                }
            }
        });
        return name[0];
    }

    private interface Condition {
        boolean check();
    }

    private void waitUntil(long timeoutMs, Condition condition) {
        long deadline = System.currentTimeMillis() + timeoutMs;
        while (System.currentTimeMillis() < deadline) {
            InstrumentationRegistry.getInstrumentation().waitForIdleSync();
            if (condition.check()) {
                return;
            }
            try {
                Thread.sleep(80L);
            } catch (InterruptedException ignored) {
            }
        }
        InstrumentationRegistry.getInstrumentation().waitForIdleSync();
        assertTrue("Condition timed out after " + timeoutMs + "ms", condition.check());
    }
}
