package com.studywithme.android.feature.course.data;

import android.content.Context;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.studywithme.android.core.network.ApiResponse;
import com.studywithme.android.di.NetworkModule;

import java.util.List;

import retrofit2.Call;

public class CourseRepository {

    private final CourseApi courseApi;

    public CourseRepository(@NonNull Context context) {
        this.courseApi = NetworkModule.createService(context, CourseApi.class);
    }

    @NonNull
    public CourseApi getApi() {
        return courseApi;
    }

    @NonNull
    public Call<ApiResponse<CourseDtos.CourseDetailDto>> getCourseDetail(@NonNull String slug) {
        return courseApi.getCourseDetail(slug);
    }

    @NonNull
    public Call<ApiResponse<List<CourseDtos.EnrolledCourseDto>>> getMyCourses() {
        return courseApi.getMyCourses();
    }

    @NonNull
    public Call<ApiResponse<List<CourseDtos.EnrolledClassDto>>> getMyClasses() {
        return courseApi.getMyClasses();
    }

    @NonNull
    public Call<ApiResponse<CourseDtos.LearningRoomDto>> getLearningRoom(
            @NonNull String slug,
            @Nullable Long lessonId
    ) {
        return courseApi.getLearningRoom(slug, lessonId);
    }

    @NonNull
    public Call<ApiResponse<CourseDtos.CourseProgressResponse>> updateLessonProgress(
            long lessonId,
            boolean completed
    ) {
        return courseApi.updateLessonProgress(new CourseDtos.LessonProgressRequest(lessonId, completed, 0));
    }

    @NonNull
    public Call<ApiResponse<List<CourseDtos.OrderDto>>> getOrderHistory() {
        return courseApi.getOrderHistory();
    }
}
