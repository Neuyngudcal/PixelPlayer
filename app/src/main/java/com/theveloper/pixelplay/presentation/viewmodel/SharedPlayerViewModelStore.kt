package com.theveloper.pixelplay.presentation.viewmodel

import androidx.activity.ComponentActivity
import androidx.annotation.MainThread
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore

/**
 * One [PlayerViewModel] for the whole process.
 *
 * [PlayerViewModel] drives `@Singleton` state holders (search, lyrics, library, sleep timer, ...) and
 * tears them down in `onCleared()`. If two activities each own an instance, closing one of them kills
 * the holders the other one is still using. The store is cleared once the last activity is gone.
 */
private object SharedPlayerViewModelStore {
    private val viewModelStore = ViewModelStore()
    private var attachedActivities = 0

    @MainThread
    fun attach(activity: ComponentActivity): ViewModelStore {
        attachedActivities++
        activity.lifecycle.addObserver(object : DefaultLifecycleObserver {
            override fun onDestroy(owner: LifecycleOwner) {
                attachedActivities--
                if (attachedActivities == 0 && !activity.isChangingConfigurations) {
                    viewModelStore.clear()
                }
            }
        })
        return viewModelStore
    }
}

@MainThread
fun ComponentActivity.sharedPlayerViewModel(): Lazy<PlayerViewModel> = lazy(LazyThreadSafetyMode.NONE) {
    ViewModelProvider(
        SharedPlayerViewModelStore.attach(this),
        defaultViewModelProviderFactory,
        defaultViewModelCreationExtras
    )[PlayerViewModel::class.java]
}
