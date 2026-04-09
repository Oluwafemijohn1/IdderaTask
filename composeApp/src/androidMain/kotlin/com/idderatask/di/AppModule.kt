package com.idderatask.di

import com.idderatask.data.DatabaseDriverFactory
import com.idderatask.data.WaterRepository
import com.idderatask.ui.WaterViewModel
import org.koin.androidx.viewmodel.dsl.viewModel
import org.koin.dsl.module

val appModule = module {
    single { DatabaseDriverFactory(get()) }
    single { WaterRepository(driverFactory = get()) }
    viewModel { WaterViewModel(repository = get(), savedStateHandle = get()) }
}
