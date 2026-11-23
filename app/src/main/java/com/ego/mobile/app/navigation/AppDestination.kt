package com.ego.mobile.app.navigation

import androidx.annotation.DrawableRes
import com.ego.mobile.R

enum class AppDestination(
    val route: String,
    val title: String,
    @DrawableRes val iconRes: Int,
) {
    HOME("home", "Início", R.drawable.ic_home),
    HABITS("habits", "Hábitos", R.drawable.ic_habits),
    TASKS("tasks", "Tarefas", R.drawable.ic_tasks),
    WORKOUTS("workouts", "Treinos", R.drawable.ic_workouts),
    HAIRCARE("haircare", "Cabelo", R.drawable.ic_haircare);
}
