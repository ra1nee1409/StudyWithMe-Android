package com.studywithme.android;

import android.app.Application;

import com.studywithme.android.di.NetworkModule;

public class StudyWithMeApp extends Application {

    @Override
    public void onCreate() {
        super.onCreate();
        NetworkModule.init(this);
    }
}
