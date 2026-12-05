package com.pranshulgg.clockmaster.screens

import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.runtime.Composable
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.pranshulgg.clockmaster.expressive.ExpressiveHomeShell
import com.pranshulgg.clockmaster.models.AlarmViewModel
import com.pranshulgg.clockmaster.models.HomeViewModel
import com.pranshulgg.clockmaster.models.TimersViewModel
import com.pranshulgg.clockmaster.models.TimezoneViewModel

@RequiresApi(Build.VERSION_CODES.O)
@Composable
fun HomeScreen(
    navController: NavController,
    viewModel: HomeViewModel = viewModel(),
    viewModelTimezone: TimezoneViewModel,
) {
    val alarmViewModel: AlarmViewModel = viewModel()
    val timersViewModel: TimersViewModel = viewModel()
    ExpressiveHomeShell(
        navController = navController,
        homeViewModel = viewModel,
        alarmViewModel = alarmViewModel,
        timezoneViewModel = viewModelTimezone,
        timersViewModel = timersViewModel,
    )
}
