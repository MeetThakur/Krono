package com.meet11.krono.presentation.navigation

import android.net.Uri
import androidx.compose.ui.graphics.vector.ImageVector
import com.meet11.krono.core.icons.KronoIcons
import com.meet11.krono.presentation.person.PersonViewModel

enum class Tab(val route: String, val title: String, val icon: () -> ImageVector, val selectedIcon: () -> ImageVector) {
    HOME("home", "Home", { KronoIcons.Home }, { KronoIcons.HomeFill }),
    CONTESTS("contests", "Contests", { KronoIcons.Calendar }, { KronoIcons.CalendarFill }),
    STANDINGS("standings", "Standings", { KronoIcons.Standings }, { KronoIcons.StandingsFill });

    companion object {
        fun of(route: String?): Tab? = entries.firstOrNull { it.route == route }
    }
}

object Routes {
    const val SETTINGS = "settings"
    const val PERSON = "person/{${PersonViewModel.ARG_ID}}"
    fun person(id: String) = "person/${Uri.encode(id)}"
}
