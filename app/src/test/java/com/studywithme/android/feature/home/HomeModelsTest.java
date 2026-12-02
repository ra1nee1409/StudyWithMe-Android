package com.studywithme.android.feature.home;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import com.studywithme.android.core.network.ApiResponse;
import com.studywithme.android.core.ui.NetworkImageLoader;
import com.studywithme.android.feature.home.data.HomeModels;

import org.junit.Test;

import java.lang.reflect.Type;
import java.math.BigDecimal;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Map;

public class HomeModelsTest {

    @Test
    public void formatVnd_formatsPositiveAndFallback() {
        assertEquals("160.000đ", HomeModels.formatVnd(new BigDecimal("160000")));
        assertEquals("1.500.000đ", HomeModels.formatVnd(new BigDecimal("1500000")));
        assertEquals("Liên hệ", HomeModels.formatVnd(BigDecimal.ZERO));
        assertEquals("Liên hệ", HomeModels.formatVnd(new BigDecimal("-100")));
        assertEquals("Liên hệ", HomeModels.formatVnd(null));
    }

    @Test
    public void mapTutorsFromApi_mapsFieldsPricesAndFallbacks() {
        HomeModels.FeaturedTutorDto dto = new HomeModels.FeaturedTutorDto();
        dto.id = 10L;
        dto.hoTen = "ThS. Nguyễn An";
        dto.tieuDeChuyenMon = "Toán nâng cao - Luyện thi vào 10";
        dto.anhDaiDien = "/uploads/avatar.jpg";
        dto.rating = 4.9;

        List<HomeModels.HomeTutorItem> mapped = HomeModels.mapTutorsFromApi(
                Collections.singletonList(dto),
                Collections.singletonMap(10L, new BigDecimal("200000"))
        );

        assertEquals(1, mapped.size());
        HomeModels.HomeTutorItem item = mapped.get(0);
        assertEquals("ThS. Nguyễn An", item.name);
        assertEquals("Toán nâng cao", item.primaryTag);
        assertEquals("Luyện thi vào 10", item.secondaryTag);
        assertEquals("200.000đ", item.priceText);
        assertTrue(item.showUnitSuffix);

        // Missing fee falls back to "Liên hệ" without /buổi suffix
        List<HomeModels.HomeTutorItem> noFee = HomeModels.mapTutorsFromApi(
                Collections.singletonList(dto),
                Collections.emptyMap()
        );
        assertEquals("Liên hệ", noFee.get(0).priceText);
        assertFalse(noFee.get(0).showUnitSuffix);
    }

    @Test
    public void mapCoursesFromApi_handlesDiscountFreeAndInvalidEntries() {
        HomeModels.FeaturedCourseDto paid = new HomeModels.FeaturedCourseDto();
        paid.id = 162L;
        paid.tieuDe = "Toán THPT 9+";
        paid.duongDanSlug = "toan-thpt-9";
        paid.tenGiangVien = "Thầy Nam";
        paid.giaGoc = new BigDecimal("1500000");
        paid.giaHienTai = new BigDecimal("899000");
        paid.soHocVien = 1240;

        HomeModels.FeaturedCourseDto free = new HomeModels.FeaturedCourseDto();
        free.id = 163L;
        free.tieuDe = "Khóa miễn phí";
        free.duongDanSlug = "khoa-mien-phi";
        free.giaGoc = BigDecimal.ZERO;
        free.giaHienTai = BigDecimal.ZERO;
        free.soHocVien = -5;

        HomeModels.FeaturedCourseDto missingSlug = new HomeModels.FeaturedCourseDto();
        missingSlug.id = 164L;
        missingSlug.tieuDe = "Invalid";

        List<HomeModels.HomeCourseItem> mapped = HomeModels.mapCoursesFromApi(
                Arrays.asList(paid, free, missingSlug)
        );
        assertEquals(2, mapped.size());
        assertEquals("899.000đ", mapped.get(0).priceText);
        assertEquals("1.500.000đ", mapped.get(0).originalPriceText);
        assertEquals("Miễn phí", mapped.get(1).priceText);
        assertNull(mapped.get(1).originalPriceText);
        assertEquals(0, mapped.get(1).studentCount);
    }

    @Test
    public void filterTutors_filtersBySearchTagAndCombined() {
        List<HomeModels.HomeTutorItem> all = HomeModels.defaultTutors();

        assertEquals(3, HomeModels.filterTutors(all, "", "Tất cả").size());
        assertEquals(1, HomeModels.filterTutors(all, "", "IELTS 6.5+").size());
        assertEquals("Thầy Trần Hoàng", HomeModels.filterTutors(all, "IELTS", "Tất cả").get(0).name);
        assertEquals(1, HomeModels.filterTutors(all, "toán", "Toán 9 ôn thi vào 10").size());
        assertTrue(HomeModels.filterTutors(all, "toán", "IELTS 6.5+").isEmpty());
        assertTrue(HomeModels.filterTutors(all, "không tồn tại", "Tất cả").isEmpty());
    }

    @Test
    public void mapCategoriesFromApi_padsToFourSlots() {
        HomeModels.CategoryDto dto = new HomeModels.CategoryDto();
        dto.id = 5L;
        dto.tenDanhMuc = "Toán THPT";
        dto.soKhoaHoc = 3;
        dto.soLopHoc = 2;

        List<HomeModels.HomeCategoryItem> items = HomeModels.mapCategoriesFromApi(
                Collections.singletonList(dto)
        );
        assertEquals(4, items.size());
        assertEquals("Toán THPT", items.get(0).title);
        assertEquals("5 khóa/lớp", items.get(0).subtitle);
    }

    @Test
    public void resolveUrl_handlesRelativeAndAbsoluteUrls() {
        assertEquals(
                "http://10.0.2.2:8080/uploads/a.png",
                NetworkImageLoader.resolveUrl("http://10.0.2.2:8080/", "/uploads/a.png")
        );
        assertEquals(
                "https://cdn.example.com/a.png",
                NetworkImageLoader.resolveUrl("http://10.0.2.2:8080/", "https://cdn.example.com/a.png")
        );
        assertNull(NetworkImageLoader.resolveUrl("http://10.0.2.2:8080/", "  "));
    }

    @Test
    public void apiResponse_deserializesVietnameseAndEnglishKeys() {
        Gson gson = new Gson();
        Type type = new TypeToken<ApiResponse<Map<String, Long>>>() {}.getType();

        ApiResponse<Map<String, Long>> vi = gson.fromJson(
                "{\"thanhCong\":true,\"thongBao\":\"OK\",\"duLieu\":{\"count\":3}}",
                type
        );
        assertTrue(vi.isSuccess());
        assertEquals(Long.valueOf(3L), vi.getData().get("count"));

        ApiResponse<Map<String, Long>> en = gson.fromJson(
                "{\"success\":false,\"message\":\"Err\"}",
                type
        );
        assertFalse(en.isSuccess());
        assertEquals("Err", en.getMessage());
    }
}
