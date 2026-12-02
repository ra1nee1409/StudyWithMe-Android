package com.studywithme.android.feature.tutor;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import com.studywithme.android.feature.tutor.data.TutorDtos;
import com.studywithme.android.feature.tutor.ui.TutorSearchAdapter;

import org.junit.Test;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;

public class TutorSearchFilterTest {

    private final List<TutorSearchAdapter.TutorCardModel> tutors = TutorSearchAdapter.sampleTutors();

    @Test
    public void sortByRatingDescAndAsc_ordersCorrectly() {
        List<TutorSearchAdapter.TutorCardModel> highFirst = TutorSearchAdapter.filterAndSort(
                tutors, "Tất cả", "", null, null, TutorSearchAdapter.SortOption.RATING_DESC
        );
        assertEquals(5.0, highFirst.get(0).rating, 0.001);
        assertEquals(4.92, highFirst.get(highFirst.size() - 1).rating, 0.001);

        List<TutorSearchAdapter.TutorCardModel> lowFirst = TutorSearchAdapter.filterAndSort(
                tutors, "Tất cả", "", null, null, TutorSearchAdapter.SortOption.RATING_ASC
        );
        assertEquals(4.92, lowFirst.get(0).rating, 0.001);
        assertEquals(5.0, lowFirst.get(lowFirst.size() - 1).rating, 0.001);
    }

    @Test
    public void sortByPriceAscAndDesc_ordersCorrectly() {
        List<TutorSearchAdapter.TutorCardModel> cheapFirst = TutorSearchAdapter.filterAndSort(
                tutors, "Tất cả", "", null, null, TutorSearchAdapter.SortOption.PRICE_ASC
        );
        assertEquals(150000, cheapFirst.get(0).priceValue);
        assertEquals(180000, cheapFirst.get(cheapFirst.size() - 1).priceValue);

        List<TutorSearchAdapter.TutorCardModel> expensiveFirst = TutorSearchAdapter.filterAndSort(
                tutors, "Tất cả", "", null, null, TutorSearchAdapter.SortOption.PRICE_DESC
        );
        assertEquals(180000, expensiveFirst.get(0).priceValue);
        assertEquals(150000, expensiveFirst.get(expensiveFirst.size() - 1).priceValue);
    }

    @Test
    public void customPriceRangeSubjectAndQuery_filterAccurately() {
        // Closed range & inverted range auto-normalization
        List<TutorSearchAdapter.TutorCardModel> range = TutorSearchAdapter.filterAndSort(
                tutors, "Tất cả", "", 160000, 170000, TutorSearchAdapter.SortOption.PRICE_ASC
        );
        assertEquals(2, range.size());
        assertEquals(160000, range.get(0).priceValue);
        assertEquals(170000, range.get(1).priceValue);

        List<TutorSearchAdapter.TutorCardModel> inverted = TutorSearchAdapter.filterAndSort(
                tutors, "Tất cả", "", 170000, 160000, TutorSearchAdapter.SortOption.PRICE_ASC
        );
        assertEquals(2, inverted.size());
        assertEquals(160000, inverted.get(0).priceValue);
        assertEquals(170000, inverted.get(1).priceValue);

        // Single-sided bounds (min only, max only)
        assertEquals(2, TutorSearchAdapter.filterAndSort(
                tutors, "Tất cả", "", 170000, null, TutorSearchAdapter.SortOption.DEFAULT
        ).size());
        assertEquals(2, TutorSearchAdapter.filterAndSort(
                tutors, "Tất cả", "", null, 160000, TutorSearchAdapter.SortOption.DEFAULT
        ).size());

        // Subject + case-insensitive keyword filter
        List<TutorSearchAdapter.TutorCardModel> math = TutorSearchAdapter.filterAndSort(
                tutors, "Môn Toán", "hoàng yến", null, null, TutorSearchAdapter.SortOption.DEFAULT
        );
        assertEquals(1, math.size());
        assertTrue(math.get(0).name.contains("Lê Hoàng Yến"));

        assertTrue(TutorSearchAdapter.filterAndSort(
                tutors, "Tất cả", "", 300000, null, TutorSearchAdapter.SortOption.DEFAULT
        ).isEmpty());
    }

    @Test
    public void tutorDtos_computeNextSlotIsoRange_handlesFutureSameDayPastRolloverAndInvalidEnd() {
        TutorDtos.ScheduleSlotDto slot = new TutorDtos.ScheduleSlotDto();
        slot.thuTrongTuan = "THU_TU"; // Wednesday
        slot.gioBatDau = "19:00:00";
        slot.gioKetThuc = "20:30:00";

        // Same day > 15 min before start -> stays today
        LocalDateTime wedAfternoon = LocalDateTime.of(2026, 12, 2, 16, 0);
        String[] sameDay = TutorDtos.computeNextSlotIsoRange(slot, wedAfternoon);
        assertEquals("2026-12-02T19:00:00", sameDay[0]);
        assertEquals("2026-12-02T20:30:00", sameDay[1]);

        // Same day within 15 min of start -> rolls over to next week
        LocalDateTime wedTooClose = LocalDateTime.of(2026, 12, 2, 18, 50);
        String[] nextWeek = TutorDtos.computeNextSlotIsoRange(slot, wedTooClose);
        assertEquals("2026-12-09T19:00:00", nextWeek[0]);

        // End time <= start time -> auto-corrects to +60 min
        slot.gioKetThuc = "18:00:00";
        String[] fixedEnd = TutorDtos.computeNextSlotIsoRange(slot, wedAfternoon);
        assertEquals("2026-12-02T20:00:00", fixedEnd[1]);
    }

    @Test
    public void tutorDtos_mapTutorProfilesAndDateFormatting_workCorrectly() {
        TutorDtos.TutorProfileDto profile = new TutorDtos.TutorProfileDto();
        profile.id = 513L;
        profile.nguoiDung = new TutorDtos.TutorUserDto();
        profile.nguoiDung.hoTen = "Cô Mai Anh";
        profile.tieuDeChuyenMon = "Thạc sĩ Ngôn ngữ - IELTS Overall 8.5";

        List<TutorSearchAdapter.TutorCardModel> cards = TutorDtos.mapTutorProfilesToCards(
                Collections.singletonList(profile),
                Collections.singletonMap(513L, new BigDecimal("220000")),
                Collections.singletonMap(513L, "Thứ 4 • 19:00 - 20:30")
        );
        assertEquals(1, cards.size());
        assertEquals("Cô Mai Anh", cards.get(0).name);
        assertEquals(220000, cards.get(0).priceValue);
        assertEquals("220.000đ", cards.get(0).priceText);
        assertEquals("Tiếng Anh / IELTS", cards.get(0).subjectKey);
        assertEquals("19:00 • 04/12/2026", TutorDtos.formatIsoDateTime("2026-12-04T19:00:00"));
    }
}
