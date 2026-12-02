package com.studywithme.android.feature.tutor.ui;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.studywithme.android.feature.tutor.data.TutorRepository;

import java.util.List;

public class TutorListViewModel extends AndroidViewModel {

    private final TutorRepository repository;
    private final MutableLiveData<List<TutorSearchAdapter.TutorCardModel>> tutors =
            new MutableLiveData<>(TutorSearchAdapter.sampleTutors());

    public TutorListViewModel(@NonNull Application application) {
        super(application);
        this.repository = new TutorRepository(application);
        refresh();
    }

    @NonNull
    public LiveData<List<TutorSearchAdapter.TutorCardModel>> getTutors() {
        return tutors;
    }

    public void refresh() {
        repository.loadPublicTutors((cards, fromApi) -> tutors.postValue(cards));
    }
}
