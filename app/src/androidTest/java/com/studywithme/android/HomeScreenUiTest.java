package com.studywithme.android;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import android.view.View;
import android.widget.EditText;
import android.widget.TextView;

import androidx.test.core.app.ActivityScenario;
import androidx.test.ext.junit.rules.ActivityScenarioRule;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;

import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.studywithme.android.di.NetworkModule;

import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

/**
 * Offline-safe UI regression suite covering all 5 tabs, filters, sort/price controls, and auth validation.
 */
@RunWith(AndroidJUnit4.class)
public class HomeScreenUiTest {

    @Rule
    public ActivityScenarioRule<MainActivity> activityRule =
            new ActivityScenarioRule<>(MainActivity.class);

    @Before
    public void resetGuestSession() {
        NetworkModule.provideTokenManager(
                InstrumentationRegistry.getInstrumentation().getTargetContext()
        ).clearSession();
    }

    @Test
    public void homeScreen_rendersBrandShellSearchFilterAndResetCleanly() {
        ActivityScenario<MainActivity> scenario = activityRule.getScenario();
        UiTestSupport.waitForAdapterAtLeast(scenario, R.id.rvFeaturedTutors, 3);

        scenario.onActivity(activity -> {
            assertEquals(View.VISIBLE, activity.findViewById(R.id.homeHeaderBar).getVisibility());
            assertEquals(View.VISIBLE, activity.findViewById(R.id.ivBrandMark).getVisibility());
            assertEquals(View.VISIBLE, activity.findViewById(R.id.ivBrandWordmark).getVisibility());
            assertEquals(View.GONE, activity.findViewById(R.id.toolbar).getVisibility());
            TextView heroTitle = activity.findViewById(R.id.tvHeroTitle);
            assertTrue(heroTitle.getText().toString().contains("Gia sư 1-Kèm-1 chất lượng"));
            BottomNavigationView bottomNav = activity.findViewById(R.id.bottom_navigation);
            assertEquals(5, bottomNav.getMenu().size());

            // Chip filter + empty search + reset
            activity.findViewById(R.id.chipMath9).performClick();
        });
        UiTestSupport.waitForAdapterAtLeast(scenario, R.id.rvFeaturedTutors, 1);

        scenario.onActivity(activity -> {
            ((EditText) activity.findViewById(R.id.etSearch)).setText("khong_ton_tai_xyz");
            assertEquals(View.VISIBLE, activity.findViewById(R.id.btnClearSearch).getVisibility());
            assertEquals(View.VISIBLE, activity.findViewById(R.id.layoutTutorEmpty).getVisibility());
        });
        UiTestSupport.waitForAdapterCount(scenario, R.id.rvFeaturedTutors, 0);

        scenario.onActivity(activity -> activity.findViewById(R.id.btnResetFilter).performClick());
        UiTestSupport.waitForAdapterAtLeast(scenario, R.id.rvFeaturedTutors, 3);
        scenario.onActivity(activity -> {
            assertEquals("", ((EditText) activity.findViewById(R.id.etSearch)).getText().toString());
            assertEquals(View.GONE, activity.findViewById(R.id.btnClearSearch).getVisibility());
            assertEquals(View.GONE, activity.findViewById(R.id.layoutTutorEmpty).getVisibility());
        });
    }

    @Test
    public void allTabsAndAuthValidation_workOfflineWithoutCrashing() {
        ActivityScenario<MainActivity> scenario = activityRule.getScenario();

        // Tab 2: Tìm gia sư (4 sort options + collapsible custom/inverted price range + reset)
        UiTestSupport.selectTabAndWait(scenario, R.id.tutorListFragment);
        UiTestSupport.waitForAdapterAtLeast(scenario, R.id.rvTutors, 1);
        int initialCount = UiTestSupport.getAdapterCount(scenario, R.id.rvTutors);

        scenario.onActivity(a -> {
            assertEquals(View.VISIBLE, a.findViewById(R.id.brandHeaderContainer).getVisibility());
            assertEquals(View.GONE, a.findViewById(R.id.toolbar).getVisibility());
            a.findViewById(R.id.chipSortRatingDesc).performClick();
            assertEquals(View.VISIBLE, a.findViewById(R.id.viewFilterActiveDot).getVisibility());
            a.findViewById(R.id.chipSortRatingAsc).performClick();
            a.findViewById(R.id.chipSortPriceAsc).performClick();
            a.findViewById(R.id.chipSortPriceDesc).performClick();
            a.findViewById(R.id.chipSortPriceDesc).performClick();
            assertEquals(View.GONE, a.findViewById(R.id.viewFilterActiveDot).getVisibility());

            assertEquals(View.GONE, a.findViewById(R.id.cardPriceRange).getVisibility());
            a.findViewById(R.id.btnTutorFilterToggle).performClick();
            assertEquals(View.VISIBLE, a.findViewById(R.id.cardPriceRange).getVisibility());
            ((EditText) a.findViewById(R.id.etPriceMin)).setText("100000");
            ((EditText) a.findViewById(R.id.etPriceMax)).setText("300000");
        });
        InstrumentationRegistry.getInstrumentation().waitForIdleSync();
        int normalCount = UiTestSupport.getAdapterCount(scenario, R.id.rvTutors);

        scenario.onActivity(a -> {
            ((EditText) a.findViewById(R.id.etPriceMin)).setText("300000");
            ((EditText) a.findViewById(R.id.etPriceMax)).setText("100000");
        });
        UiTestSupport.waitForAdapterCount(scenario, R.id.rvTutors, normalCount);

        scenario.onActivity(a -> {
            ((EditText) a.findViewById(R.id.etPriceMin)).setText("9000000");
            ((EditText) a.findViewById(R.id.etPriceMax)).setText("9990000");
        });
        UiTestSupport.waitForAdapterCount(scenario, R.id.rvTutors, 0);
        scenario.onActivity(a -> {
            assertEquals(View.VISIBLE, a.findViewById(R.id.layoutTutorSearchEmpty).getVisibility());
            a.findViewById(R.id.btnTutorResetFilters).performClick();
        });
        UiTestSupport.waitForAdapterAtLeast(scenario, R.id.rvTutors, initialCount);

        // Tab 3: Lớp của tôi (3-tab toggle + detail/chat navigation)
        UiTestSupport.selectTabAndWait(scenario, R.id.courseListFragment);
        scenario.onActivity(a -> {
            assertEquals(View.VISIBLE, a.findViewById(R.id.layoutActiveClasses).getVisibility());
            a.findViewById(R.id.tabUpcomingClasses).performClick();
            assertEquals(View.VISIBLE, a.findViewById(R.id.layoutEmptyClasses).getVisibility());
            assertTrue(((TextView) a.findViewById(R.id.tvEmptyClassTitle)).getText().toString().contains("sắp diễn ra"));
            a.findViewById(R.id.tabCompletedClasses).performClick();
            assertTrue(((TextView) a.findViewById(R.id.tvEmptyClassTitle)).getText().toString().contains("hoàn thành"));
            a.findViewById(R.id.tabActiveClasses).performClick();
            a.findViewById(R.id.btnClassChatTutor).performClick();
        });

        // Tab 4: Tin nhắn (search, filter, mark all read, open chat room)
        UiTestSupport.waitForDestination(scenario, R.id.conversationListFragment);
        UiTestSupport.waitForAdapterCount(scenario, R.id.rvConversations, 4);
        scenario.onActivity(a -> ((EditText) a.findViewById(R.id.etChatSearch)).setText("StudyWithMe"));
        UiTestSupport.waitForAdapterCount(scenario, R.id.rvConversations, 1);
        scenario.onActivity(a -> a.findViewById(R.id.btnChatClearSearch).performClick());
        UiTestSupport.waitForAdapterCount(scenario, R.id.rvConversations, 4);
        scenario.onActivity(a -> a.findViewById(R.id.chipChatClass).performClick());
        UiTestSupport.waitForAdapterCount(scenario, R.id.rvConversations, 0);
        scenario.onActivity(a -> {
            assertEquals(View.VISIBLE, a.findViewById(R.id.tvChatEmpty).getVisibility());
            a.findViewById(R.id.chipChatAll).performClick();
            a.findViewById(R.id.btnMarkAllRead).performClick();
            assertEquals(View.GONE, a.findViewById(R.id.btnMarkAllRead).getVisibility());
            assertEquals("Tất cả", ((TextView) a.findViewById(R.id.chipChatAll)).getText().toString());
        });

        // Tab 5: Tài khoản -> Login -> validation -> Register -> validation -> Guest back to Home
        UiTestSupport.selectTabAndWait(scenario, R.id.profileFragment);
        scenario.onActivity(a -> {
            assertNotNull(a.findViewById(R.id.btnTopUpSessions));
            android.widget.CompoundButton sw = a.findViewById(R.id.switchReminders);
            assertTrue(sw.isChecked());
            sw.performClick();
            assertFalse(NetworkModule.provideTokenManager(a).isRemindersEnabled());
            sw.performClick();
            assertTrue(NetworkModule.provideTokenManager(a).isRemindersEnabled());
            a.findViewById(R.id.btnLogout).performClick();
        });
        UiTestSupport.waitForDestination(scenario, R.id.loginFragment);
        scenario.onActivity(a -> {
            assertEquals(View.GONE, a.findViewById(R.id.bottom_navigation).getVisibility());
            assertEquals(View.VISIBLE, a.findViewById(R.id.toolbar).getVisibility());
            a.findViewById(R.id.btnLoginSubmit).performClick();
            assertEquals(View.VISIBLE, a.findViewById(R.id.loginErrorBanner).getVisibility());
            a.findViewById(R.id.btnGoToRegister).performClick();
        });
        UiTestSupport.waitForDestination(scenario, R.id.registerFragment);
        scenario.onActivity(a -> {
            a.findViewById(R.id.btnRegisterSubmit).performClick();
            assertEquals(View.VISIBLE, a.findViewById(R.id.registerErrorBanner).getVisibility());
            a.findViewById(R.id.btnBackToLogin).performClick();
        });
        UiTestSupport.waitForDestination(scenario, R.id.loginFragment);
        scenario.onActivity(a -> a.findViewById(R.id.btnContinueGuest).performClick());
        UiTestSupport.waitForDestination(scenario, R.id.homeFragment);
        scenario.onActivity(a -> assertEquals(View.VISIBLE, a.findViewById(R.id.bottom_navigation).getVisibility()));
    }
}
