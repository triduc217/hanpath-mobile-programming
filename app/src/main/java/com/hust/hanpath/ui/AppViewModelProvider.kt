package com.hust.hanpath.ui

import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewmodel.CreationExtras
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.hust.hanpath.HanPathApplication
import com.hust.hanpath.data.AppContainer
import com.hust.hanpath.ui.components.StrokeViewModel
import com.hust.hanpath.ui.learn.LearnViewModel
import com.hust.hanpath.ui.learn.LessonViewModel
import com.hust.hanpath.ui.learn.LevelViewModel
import com.hust.hanpath.ui.learn.UnitViewModel
import com.hust.hanpath.ui.lookup.LookupViewModel
import com.hust.hanpath.ui.lookup.WordDetailViewModel
import com.hust.hanpath.ui.practice.ExamViewModel
import com.hust.hanpath.ui.practice.PracticeViewModel
import com.hust.hanpath.ui.practice.ReadingViewModel
import com.hust.hanpath.ui.progress.BookmarksViewModel
import com.hust.hanpath.ui.progress.ProgressViewModel
import com.hust.hanpath.ui.review.ReviewViewModel
import com.hust.hanpath.ui.today.TodayViewModel

/**
 * Factory tạo mọi ViewModel của app (Manual DI, Bài 8): lấy repository từ AppContainer
 * trong lớp Application, tham số route lấy từ SavedStateHandle.
 */
object AppViewModelProvider {
    val Factory: ViewModelProvider.Factory = viewModelFactory {
        initializer {
            val c = container()
            RootViewModel(c.vocabularyRepository, c.preferencesRepository, c.speechPlayer)
        }
        initializer {
            val c = container()
            TodayViewModel(c.studyRepository, c.progressRepository, c.preferencesRepository, c.vocabularyRepository)
        }
        initializer {
            val c = container()
            LearnViewModel(c.vocabularyRepository, c.studyRepository, c.progressRepository)
        }
        initializer {
            val c = container()
            LevelViewModel(createSavedStateHandle(), c.vocabularyRepository, c.contentRepository, c.progressRepository)
        }
        initializer {
            val c = container()
            LessonViewModel(
                createSavedStateHandle(), c.vocabularyRepository, c.studyRepository,
                c.progressRepository, c.contentRepository
            )
        }
        initializer {
            val c = container()
            UnitViewModel(
                createSavedStateHandle(), c.contentRepository, c.vocabularyRepository,
                c.studyRepository, c.progressRepository
            )
        }
        initializer {
            val c = container()
            ReviewViewModel(c.studyRepository, c.vocabularyRepository, c.preferencesRepository)
        }
        initializer {
            val c = container()
            PracticeViewModel(c.contentRepository, c.progressRepository)
        }
        initializer {
            val c = container()
            ExamViewModel(createSavedStateHandle(), c.contentRepository, c.progressRepository, c.studyRepository)
        }
        initializer {
            ReadingViewModel(createSavedStateHandle(), container().contentRepository)
        }
        initializer {
            LookupViewModel(createSavedStateHandle(), container().vocabularyRepository)
        }
        initializer {
            val c = container()
            WordDetailViewModel(
                createSavedStateHandle(), c.vocabularyRepository, c.contentRepository,
                c.studyRepository, c.progressRepository
            )
        }
        initializer {
            val c = container()
            ProgressViewModel(
                c.studyRepository, c.vocabularyRepository, c.progressRepository,
                c.preferencesRepository, c.speechPlayer, c.reminderScheduler
            )
        }
        initializer { BookmarksViewModel(container().progressRepository) }
        initializer { StrokeViewModel(container().strokeRepository) }
    }
}

/** Lấy AppContainer từ đối tượng Application (APPLICATION_KEY có sẵn trong CreationExtras). */
fun CreationExtras.container(): AppContainer =
    (this[APPLICATION_KEY] as HanPathApplication).container
