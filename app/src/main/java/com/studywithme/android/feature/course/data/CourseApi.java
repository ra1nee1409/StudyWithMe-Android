package com.studywithme.android.feature.course.data;

import com.studywithme.android.core.network.ApiResponse;
import com.studywithme.android.core.network.PageResponse;

import java.util.List;

import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.GET;
import retrofit2.http.POST;
import retrofit2.http.Path;
import retrofit2.http.Query;

/**
 * Retrofit endpoints matching StudyWithMe PublicApiController & StudentApiController.
 */
public interface CourseApi {

    @GET("api/public/khoa-hoc")
    Call<ApiResponse<PageResponse<CourseDtos.CourseDetailDto>>> getPublicCourses(
            @Query("keyword") String keyword,
            @Query("page") int page,
            @Query("size") int size
    );

    @GET("api/public/khoa-hoc/{slug}")
    Call<ApiResponse<CourseDtos.CourseDetailDto>> getCourseDetail(@Path("slug") String slug);

    @GET("api/hoc-vien/khoa-hoc")
    Call<ApiResponse<List<CourseDtos.EnrolledCourseDto>>> getMyCourses();

    @GET("api/hoc-vien/lop-hoc")
    Call<ApiResponse<List<CourseDtos.EnrolledClassDto>>> getMyClasses();

    @GET("api/hoc-vien/hoc-tap/{slug}")
    Call<ApiResponse<CourseDtos.LearningRoomDto>> getLearningRoom(
            @Path("slug") String slug,
            @Query("lessonId") Long lessonId
    );

    @POST("api/hoc-vien/tien-do")
    Call<ApiResponse<CourseDtos.CourseProgressResponse>> updateLessonProgress(
            @Body CourseDtos.LessonProgressRequest request
    );

    @GET("api/hoc-vien/don-hang")
    Call<ApiResponse<List<CourseDtos.OrderDto>>> getOrderHistory();
}
