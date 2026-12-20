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

import androidx.recyclerview.widget.RecyclerView;
import androidx.test.core.app.ActivityScenario;
import androidx.test.ext.junit.rules.ActivityScenarioRule;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;

import com.google.android.material.textfield.TextInputLayout;
import com.studywithme.android.core.network.ApiResponse;
import com.studywithme.android.core.network.PageResponse;
import com.studywithme.android.core.storage.TokenManager;
import com.studywithme.android.di.NetworkModule;
import com.studywithme.android.feature.auth.data.AuthDtos;
import com.studywithme.android.feature.auth.data.AuthRepository;
import com.studywithme.android.feature.course.data.CourseDtos;
import com.studywithme.android.feature.course.data.CourseRepository;
import com.studywithme.android.feature.notification.data.NotificationDtos;
import com.studywithme.android.feature.notification.data.NotificationRepository;
import com.studywithme.android.feature.profile.data.ProfileDtos;
import com.studywithme.android.feature.profile.data.ProfileRepository;
import com.studywithme.android.feature.tutor.data.TutorDtos;
import com.studywithme.android.feature.tutor.data.TutorRepository;

import org.junit.Assume;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import retrofit2.Response;

/**
 * Live end-to-end verification against running StudyWithMe Spring Boot backend (http://10.0.2.2:8080/).
 * Automatically skipped when backend is offline so offline CI runs stay green.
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
        Assume.assumeTrue("Backend http://10.0.2.2:8080/ is not reachable", UiTestSupport.isBackendReachable());
    }

    @Test
    public void livePublicApi_syncsHomeBannersCategoriesTutorsCoursesAndSubScreens() {
        ActivityScenario<MainActivity> scenario = activityRule.getScenario();

        UiTestSupport.waitUntil(8000L, () -> {
            String[] texts = new String[2];
            int[] counts = new int[]{0, 0};
            scenario.onActivity(a -> {
                TextView badge = a.findViewById(R.id.tvHeroBadge);
                TextView cat1 = a.findViewById(R.id.tvCat1Title);
                RecyclerView rvTutors = a.findViewById(R.id.rvFeaturedTutors);
                RecyclerView rvCourses = a.findViewById(R.id.rvFeaturedCourses);
                texts[0] = badge != null ? badge.getText().toString() : "";
                texts[1] = cat1 != null ? cat1.getText().toString() : "";
                counts[0] = (rvTutors != null && rvTutors.getAdapter() != null) ? rvTutors.getAdapter().getItemCount() : 0;
                counts[1] = (rvCourses != null && rvCourses.getAdapter() != null) ? rvCourses.getAdapter().getItemCount() : 0;
            });
            return texts[0].contains("THPT") && texts[1].contains("Cấp 1") && counts[0] >= 3 && counts[1] >= 2;
        });

        // Header notifications -> NotificationFragment -> back
        scenario.onActivity(a -> a.findViewById(R.id.btnHeaderNotifications).performClick());
        UiTestSupport.waitForDestination(scenario, R.id.notificationFragment);
        scenario.onActivity(MainActivity::onSupportNavigateUp);
        UiTestSupport.waitForDestination(scenario, R.id.homeFragment);

        // Hero CTA -> Booking1k1Fragment -> back
        scenario.onActivity(a -> a.findViewById(R.id.btnHeroCta).performClick());
        UiTestSupport.waitForDestination(scenario, R.id.booking1k1Fragment);
        scenario.onActivity(MainActivity::onSupportNavigateUp);
        UiTestSupport.waitForDestination(scenario, R.id.homeFragment);

        // Header shortcuts -> TutorList & Profile
        scenario.onActivity(a -> a.findViewById(R.id.btnHeaderSearch).performClick());
        UiTestSupport.waitForDestination(scenario, R.id.tutorListFragment);
        scenario.onActivity(a -> a.findViewById(R.id.btnHeaderProfile).performClick());
        UiTestSupport.waitForDestination(scenario, R.id.profileFragment);
    }

    @Test
    public void liveAuthenticatedLifecycle_authBookingCourseNotifProfilePasswordAnd401() throws Exception {
        ActivityScenario<MainActivity> scenario = activityRule.getScenario();
        tokenManager.clearSession();
        String uniqueEmail = "e2e" + (System.currentTimeMillis() % 1_000_000_000L) + "@swm.vn";
        String fullName = "Học Viên E2E Android";
        boolean accountDeleted = false;

        try {
        // 1. Guest Login Gate -> Login -> Register
        UiTestSupport.selectTabAndWait(scenario, R.id.profileFragment);
        scenario.onActivity(a -> {
            assertEquals("Khách StudyWithMe", ((TextView) a.findViewById(R.id.tvProfileName)).getText().toString());
            assertEquals(View.GONE, a.findViewById(R.id.ivProfileVerified).getVisibility());
            a.findViewById(R.id.rowEditProfile).performClick();
        });
        UiTestSupport.waitForDestination(scenario, R.id.loginFragment);
        scenario.onActivity(a -> a.findViewById(R.id.btnGoToRegister).performClick());
        UiTestSupport.waitForDestination(scenario, R.id.registerFragment);

        // 2. Live POST /api/auth/dang-ky -> auto-prefills email on LoginFragment
        scenario.onActivity(a -> {
            ((EditText) a.findViewById(R.id.etRegFullName)).setText(fullName);
            ((EditText) a.findViewById(R.id.etRegEmail)).setText(uniqueEmail);
            ((EditText) a.findViewById(R.id.etRegPhone)).setText("0912345678");
            ((EditText) a.findViewById(R.id.etRegPassword)).setText("Test@1234");
            ((EditText) a.findViewById(R.id.etRegConfirmPassword)).setText("Test@1234");
            a.findViewById(R.id.btnRegisterSubmit).performClick();
        });
        UiTestSupport.waitForDestination(scenario, R.id.loginFragment);
        scenario.onActivity(a ->
                assertEquals(uniqueEmail, ((EditText) a.findViewById(R.id.etLoginEmail)).getText().toString())
        );

        // 3. Live GET /api/auth/check-email on blur detects newly created email
        scenario.onActivity(a -> a.findViewById(R.id.btnGoToRegister).performClick());
        UiTestSupport.waitForDestination(scenario, R.id.registerFragment);
        scenario.onActivity(a -> {
            EditText regEmail = a.findViewById(R.id.etRegEmail);
            EditText regPhone = a.findViewById(R.id.etRegPhone);
            regEmail.requestFocus();
            regEmail.setText(uniqueEmail);
            regPhone.requestFocus();
        });
        UiTestSupport.waitUntil(5000L, () -> {
            CharSequence[] err = new CharSequence[1];
            scenario.onActivity(a -> {
                TextInputLayout til = a.findViewById(R.id.tilRegEmail);
                err[0] = til != null ? til.getError() : null;
            });
            return err[0] != null && err[0].toString().contains("đã được đăng ký");
        });

        // 4. Live Wrong Login (401) -> Valid Login (200 JWT) -> Home
        scenario.onActivity(a -> a.findViewById(R.id.btnBackToLogin).performClick());
        UiTestSupport.waitForDestination(scenario, R.id.loginFragment);
        scenario.onActivity(a -> {
            ((EditText) a.findViewById(R.id.etLoginEmail)).setText(uniqueEmail);
            ((EditText) a.findViewById(R.id.etLoginPassword)).setText("WrongPass1");
            a.findViewById(R.id.btnLoginSubmit).performClick();
        });
        UiTestSupport.waitUntil(5000L, () -> {
            boolean[] shown = new boolean[]{false};
            scenario.onActivity(a -> {
                View b = a.findViewById(R.id.loginErrorBanner);
                shown[0] = b != null && b.getVisibility() == View.VISIBLE;
            });
            return shown[0];
        });
        assertFalse(tokenManager.isLoggedIn());

        scenario.onActivity(a -> {
            ((EditText) a.findViewById(R.id.etLoginPassword)).setText("Test@1234");
            a.findViewById(R.id.btnLoginSubmit).performClick();
        });
        UiTestSupport.waitForDestination(scenario, R.id.homeFragment);
        assertTrue(tokenManager.isLoggedIn());

        // 5. WBS 3 + WBS 4 + WBS 5 + WBS 6 Live REST Contracts
        TutorRepository tutorRepo = new TutorRepository(appContext);
        Response<ApiResponse<PageResponse<TutorDtos.TutorProfileDto>>> tutorsResp =
                tutorRepo.getApi().getTutors(null, null, 0, 5, "moi-nhat").execute();
        assertTrue(tutorsResp.isSuccessful());
        assertNotNull(tutorsResp.body());
        long liveTutorId = tutorsResp.body().getData().getContent().get(0).id;
        assertTrue(tutorRepo.getTutorDetail(liveTutorId).execute().isSuccessful());

        LocalDateTime start = LocalDateTime.now().plusDays(2).withHour(19).withMinute(0).withSecond(0).withNano(0);
        DateTimeFormatter iso = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss", Locale.US);
        Response<ApiResponse<TutorDtos.Booking1k1Dto>> bookResp = tutorRepo.createBooking(
                new TutorDtos.BookingCreateRequest(
                        liveTutorId, null, null,
                        start.format(iso), start.plusMinutes(90).format(iso),
                        new BigDecimal("150000"), "E2E test booking"
                )
        ).execute();
        assertTrue("POST /api/hoc-vien/dat-lich-1k1 should succeed", bookResp.isSuccessful());
        long createdBookingId = bookResp.body().getData().id;

        Response<ApiResponse<TutorDtos.Booking1k1Dto>> cancelResp =
                tutorRepo.cancelBooking(createdBookingId, "E2E cleanup").execute();
        assertTrue("PUT /api/hoc-vien/dat-lich-1k1/{id}/huy must succeed (code=" + cancelResp.code() + ")",
                cancelResp.isSuccessful());
        assertNotNull(cancelResp.body());
        assertNotNull(cancelResp.body().getData());
        assertEquals("DA_HUY", cancelResp.body().getData().trangThai);

        Response<ApiResponse<List<TutorDtos.Booking1k1Dto>>> myBookingsResp = tutorRepo.getMyBookings().execute();
        assertTrue(myBookingsResp.isSuccessful());
        boolean cancelledInDb = false;
        for (TutorDtos.Booking1k1Dto b : myBookingsResp.body().getData()) {
            if (b != null && Long.valueOf(createdBookingId).equals(b.id) && "DA_HUY".equals(b.trangThai)) {
                cancelledInDb = true;
                break;
            }
        }
        assertTrue("Booking must be DA_HUY in DB", cancelledInDb);

        CourseRepository courseRepo = new CourseRepository(appContext);
        assertTrue(courseRepo.getCourseDetail("chinh-phuc-diem-9-mon-toan-thpt").execute().isSuccessful());
        assertTrue(courseRepo.getMyCourses().execute().isSuccessful());
        assertTrue(courseRepo.getOrderHistory().execute().isSuccessful());

        NotificationRepository notifRepo = new NotificationRepository(appContext);
        Response<ApiResponse<List<NotificationDtos.NotificationDto>>> notifResp =
                notifRepo.getNotifications(10).execute();
        assertTrue(notifResp.isSuccessful());
        assertTrue(notifRepo.getUnreadCount().execute().isSuccessful());

        // 6. WBS 7 Live Edit Profile + Change Password + Re-login with NEW password
        UiTestSupport.selectTabAndWait(scenario, R.id.profileFragment);
        scenario.onActivity(a -> a.findViewById(R.id.rowEditProfile).performClick());
        UiTestSupport.waitForDestination(scenario, R.id.editProfileFragment);

        String updatedName = "Học Viên Đã Cập Nhật";
        scenario.onActivity(a -> {
            ((EditText) a.findViewById(R.id.etEditFullName)).setText(updatedName);
            ((EditText) a.findViewById(R.id.etEditPhone)).setText("0987654321");
            a.findViewById(R.id.btnSaveProfile).performClick();
        });
        UiTestSupport.waitForDestination(scenario, R.id.profileFragment);

        ProfileRepository profileRepo = new ProfileRepository(appContext);
        Response<ApiResponse<ProfileDtos.ProfileDto>> meProfile = profileRepo.getProfile().execute();
        assertTrue(meProfile.isSuccessful());
        assertEquals(updatedName, meProfile.body().getData().hoTen);

        scenario.onActivity(a -> a.findViewById(R.id.rowChangePassword).performClick());
        UiTestSupport.waitForDestination(scenario, R.id.changePasswordFragment);
        scenario.onActivity(a -> {
            ((EditText) a.findViewById(R.id.etCurrentPassword)).setText("Test@1234");
            ((EditText) a.findViewById(R.id.etNewPassword)).setText("NewPass@123");
            ((EditText) a.findViewById(R.id.etConfirmNewPassword)).setText("NewPass@123");
            a.findViewById(R.id.btnSubmitChangePassword).performClick();
        });
        UiTestSupport.waitForDestination(scenario, R.id.profileFragment);

        // 7. Logout -> Prove NEW password works -> 401 Auto-Clear
        scenario.onActivity(a -> a.findViewById(R.id.btnLogout).performClick());
        UiTestSupport.waitForDestination(scenario, R.id.loginFragment);
        assertFalse(tokenManager.isLoggedIn());
        assertNull(tokenManager.getAccessToken());

        AuthRepository authRepo = new AuthRepository(appContext);
        Response<ApiResponse<AuthDtos.AuthData>> reLogin = authRepo.login(uniqueEmail, "NewPass@123").execute();
        assertTrue("Re-login with changed password must succeed", reLogin.isSuccessful());
        assertNotNull(reLogin.body().getData().accessToken);

        // 8. Self-delete synthetic E2E account so live DB stays clean
        tokenManager.saveFullSession(reLogin.body().getData().accessToken, "0", uniqueEmail, updatedName, "ROLE_HOC_VIEN");
        Response<ApiResponse<String>> delResp = profileRepo.deleteMyAccount("NewPass@123").execute();
        assertTrue("DELETE /api/profile/me must succeed (code=" + delResp.code() + ")", delResp.isSuccessful());
        accountDeleted = true;

        tokenManager.saveFullSession("tampered.invalid.jwt", "999", uniqueEmail, updatedName, "ROLE_HOC_VIEN");
        Response<ApiResponse<Map<String, Object>>> unauthResp = authRepo.getCurrentUser().execute();
        assertEquals(401, unauthResp.code());
        assertFalse("AuthInterceptor must clear session on 401", tokenManager.isLoggedIn());
        } finally {
            if (!accountDeleted) {
                cleanupSyntheticAccount(uniqueEmail);
            }
            tokenManager.clearSession();
        }
    }

    private void cleanupSyntheticAccount(String email) {
        try {
            AuthRepository authRepo = new AuthRepository(appContext);
            ProfileRepository profileRepo = new ProfileRepository(appContext);
            for (String pwd : new String[]{"NewPass@123", "Test@1234"}) {
                Response<ApiResponse<AuthDtos.AuthData>> login = authRepo.login(email, pwd).execute();
                if (login.isSuccessful() && login.body() != null && login.body().getData() != null) {
                    tokenManager.saveFullSession(login.body().getData().accessToken, "0", email, "", "ROLE_HOC_VIEN");
                    profileRepo.deleteMyAccount(pwd).execute();
                    return;
                }
            }
        } catch (Exception ignored) {
        }
    }
}
